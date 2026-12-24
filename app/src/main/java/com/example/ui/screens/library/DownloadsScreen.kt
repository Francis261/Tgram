package com.example.ui.screens.library

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.core.database.DownloadEntity
import com.example.domain.model.DownloadStatus
import com.example.domain.model.FormatUtils
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TygramEmptyState
import com.example.ui.theme.TygramTheme

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onBack: () -> Unit,
    onTogglePauseResume: (DownloadEntity) -> Unit,
    onDelete: (String) -> Unit,
) {
    var selectedFilter by remember { mutableStateOf("ALL") }
    val totalUsed = remember(downloads) { downloads.sumOf { it.downloadedBytes } }
    val totalQueued = remember(downloads) { downloads.sumOf { it.totalBytes } }

    val filtered = remember(downloads, selectedFilter) {
        if (selectedFilter == "ALL") downloads
        else downloads.filter { it.status == selectedFilter }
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
            Text("Download Manager", style = MaterialTheme.typography.headlineMedium)
        }

        // Storage usage card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Local Media Cache", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${FormatUtils.formatBytes(totalUsed)} / ${FormatUtils.formatBytes(totalQueued)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TygramTheme.colors.accentBlue,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val progress = if (totalQueued > 0) (totalUsed.toFloat() / totalQueued.toFloat()).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = TygramTheme.colors.accentBlue,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("ALL" to "All")
                .plus(DownloadStatus.entries.map { it.name to it.label })
                .forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                    )
                }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filtered.isEmpty()) {
                item(key = "empty") {
                    TygramEmptyState(
                        icon = Icons.Outlined.Download,
                        title = "No downloads in this view",
                        subtitle = "Save media from chats or feed posts to manage them here.",
                    )
                }
            } else {
                items(filtered, key = { it.id }) { dl ->
                    val pct = if (dl.totalBytes > 0) (dl.downloadedBytes.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                    val icon = when (dl.fileType) {
                        "Video" -> Icons.Outlined.Videocam
                        "Image" -> Icons.Outlined.Image
                        else -> Icons.Outlined.Description
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = dl.fileType, tint = MaterialTheme.colorScheme.onBackground)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dl.fileName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${dl.sourceTitle} · ${dl.status.lowercase().replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when (dl.status) {
                                            "FAILED" -> TygramTheme.colors.accentRed
                                            "COMPLETED" -> TygramTheme.colors.accentGreen
                                            "ACTIVE" -> TygramTheme.colors.accentBlue
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                if (dl.status != "COMPLETED") {
                                    IconButton(onClick = { onTogglePauseResume(dl) }) {
                                        Icon(
                                            imageVector = if (dl.status == "ACTIVE") Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (dl.status == "ACTIVE") "Pause" else "Resume",
                                        )
                                    }
                                }
                                IconButton(onClick = { onDelete(dl.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete download")
                                }
                            }
                            if (dl.status != "COMPLETED") {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { pct },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (dl.status == "FAILED") TygramTheme.colors.accentRed else TygramTheme.colors.accentBlue,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${FormatUtils.formatBytes(dl.downloadedBytes)} of ${FormatUtils.formatBytes(dl.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
