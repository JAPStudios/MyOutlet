package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SessionRole
import com.example.data.Validation
import com.example.ui.AppTab
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.CompactVideoRow
import com.example.ui.components.EmptyPanel
import com.example.ui.components.MyOutletImage
import com.example.ui.theme.*

/**
 * YouTube-style "You" tab:
 * Profile header + horizontal History shelf + horizontal Watch later shelf + Playlists + clean menu rows + Notifications.
 */
@Composable
fun LibraryScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    val memberId = ui.db.activeRole.memberId

    if (memberId == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MoBg)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyPanel(
                title = "Enjoy your library",
                message = "Sign in to see your watch history, Watch later queue, playlists, and notifications.",
                icon = { Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MoMuted, modifier = Modifier.size(48.dp)) }
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { viewModel.switchRole(SessionRole.MEMBER) },
                colors = ButtonDefaults.buttonColors(containerColor = MoChipActive, contentColor = MoChipOnActive),
                shape = RoundedCornerShape(999.dp)
            ) { Text("Sign in as Member") }
        }
        return
    }

    val mediaMap = remember(ui.db.mediaItems) { ui.db.mediaItems.associateBy { it.id } }
    val channelMap = remember(ui.db.creatorChannels) { ui.db.creatorChannels.associateBy { it.id } }
    val metricsMap = remember(ui.db.mediaMetrics) { ui.db.mediaMetrics.associateBy { it.mediaItemId } }
    val myChannel = ui.db.creatorChannels.firstOrNull { it.memberId == memberId }

    val history = remember(ui.db.playbackProgress, ui.db.mediaItems, memberId) {
        ui.db.playbackProgress
            .filter { it.memberId == memberId && it.positionSeconds > 0 }
            .sortedByDescending { it.lastPlayedAt }
            .mapNotNull { p -> mediaMap[p.mediaItemId]?.takeIf { it.status == "published" }?.let { p to it } }
    }

    val watchlistItems = remember(ui.db.watchlist, ui.db.mediaItems, memberId) {
        ui.db.watchlist
            .filter { it.memberId == memberId }
            .sortedByDescending { it.savedAt }
            .mapNotNull { mediaMap[it.mediaItemId]?.takeIf { m -> m.status == "published" } }
    }

    val myPlaylists = remember(ui.db.playlists, memberId) {
        ui.db.playlists.filter { it.creatorMemberId == memberId }.sortedByDescending { it.updatedAt }
    }

    val myNotifications = remember(ui.db.notifications, memberId) {
        ui.db.notifications.filter { it.recipientMemberId == memberId }.sortedByDescending { it.createdAt }
    }

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistTitle by remember { mutableStateOf("") }
    var newPlaylistVisibility by remember { mutableStateOf("public") }
    var showNotifications by remember { mutableStateOf(false) }
    var expandedPlaylistId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MoBg),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // YouTube "You" Profile Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MoHeroGlow),
                    contentAlignment = Alignment.Center
                ) {
                    if (myChannel != null) {
                        MyOutletImage(modelKeyOrUrl = myChannel.avatarKey, contentDescription = myChannel.name, modifier = Modifier.fillMaxSize())
                    } else {
                        Text(
                            ui.db.activeRole.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MoAccent
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(ui.db.activeRole.displayName, style = MaterialTheme.typography.headlineMedium, color = MoText)
                    val handleLine = myChannel?.let { "@${it.handle} · View channel" } ?: ui.db.activeRole.label
                    Text(
                        handleLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MoMuted,
                        modifier = Modifier.clickable(enabled = myChannel != null) {
                            myChannel?.let { viewModel.openCreatorProfile(it.handle) }
                        }
                    )
                }
            }

            // Switch account / Studio / FAQ compact pill row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                item {
                    YouTubeActionChip(Icons.Filled.VideoSettings, "Your studio") { viewModel.selectTab(AppTab.STUDIO) }
                }
                item {
                    val unread = myNotifications.count { it.readAt == null }
                    YouTubeActionChip(
                        Icons.Filled.Notifications,
                        if (unread > 0) "Notifications ($unread)" else "Notifications"
                    ) { showNotifications = !showNotifications }
                }
                item {
                    YouTubeActionChip(Icons.Filled.HelpOutline, "FAQ") { viewModel.setShowFaq(true) }
                }
            }
        }

        // Notifications expandable panel
        if (showNotifications) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MoPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = MoText)
                            TextButton(onClick = viewModel::markAllNotificationsRead) {
                                Text("Mark all read", color = Color(0xFF3EA6FF))
                            }
                        }
                        if (myNotifications.isEmpty()) {
                            Text("You're all caught up.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                        } else {
                            myNotifications.forEach { n ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.markNotificationRead(n.id) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (n.readAt == null) Color(0xFF3EA6FF) else Color.Transparent)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.message, style = MaterialTheme.typography.bodyMedium, color = MoText)
                                        Text(Validation.formatRelativeTime(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MoMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // History horizontal shelf (iconic YouTube "You" tab layout)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("History", style = MaterialTheme.typography.titleLarge, color = MoText)
                Text("${history.size} watched", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            }
            if (history.isEmpty()) {
                Text(
                    "Videos you watch will appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MoMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    items(history, key = { it.second.id }) { (prog, media) ->
                        val frac = prog.positionSeconds.toFloat() / prog.durationSeconds.coerceAtLeast(1)
                        ShelfVideoCard(
                            title = media.title,
                            subtitle = channelMap[media.creatorChannelId]?.name ?: "",
                            thumbnailKey = media.thumbnailKey,
                            durationSec = media.durationSeconds,
                            progressFraction = frac,
                            onClick = { viewModel.openMedia(media.id) }
                        )
                    }
                }
            }
        }

        // Playlists shelf + "+ New playlist"
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Playlists", style = MaterialTheme.typography.titleLarge, color = MoText)
                IconButton(
                    onClick = { showCreatePlaylist = !showCreatePlaylist },
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New playlist", tint = MoText)
                }
            }

            if (showCreatePlaylist) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MoPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newPlaylistTitle,
                            onValueChange = { newPlaylistTitle = it },
                            label = { Text("Playlist title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("public", "unlisted", "private").forEach { vis ->
                                FilterChip(
                                    selected = newPlaylistVisibility == vis,
                                    onClick = { newPlaylistVisibility = vis },
                                    label = { Text(vis.replaceFirstChar { it.uppercase() }) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoChipActive, selectedLabelColor = MoChipOnActive)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = MoMuted) }
                            Button(
                                onClick = {
                                    viewModel.createPlaylist(newPlaylistTitle, "", newPlaylistVisibility) {
                                        newPlaylistTitle = ""
                                        showCreatePlaylist = false
                                    }
                                },
                                enabled = newPlaylistTitle.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = MoChipActive, contentColor = MoChipOnActive)
                            ) { Text("Create") }
                        }
                    }
                }
            }

            if (myPlaylists.isEmpty()) {
                Text(
                    "Tap + to create a playlist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MoMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    items(myPlaylists, key = { it.id }) { pl ->
                        val count = ui.db.playlistItems.count { it.playlistId == pl.id }
                        val firstThumb = ui.db.playlistItems
                            .filter { it.playlistId == pl.id }
                            .minByOrNull { it.position }
                            ?.let { mediaMap[it.mediaItemId]?.thumbnailKey } ?: "documentary"
                        ShelfVideoCard(
                            title = pl.title,
                            subtitle = "${pl.visibility.replaceFirstChar { it.uppercase() }} · $count videos",
                            thumbnailKey = firstThumb,
                            durationSec = 0,
                            progressFraction = null,
                            onClick = { expandedPlaylistId = if (expandedPlaylistId == pl.id) null else pl.id }
                        )
                    }
                }
            }

            expandedPlaylistId?.let { plId ->
                val pl = myPlaylists.firstOrNull { it.id == plId }
                if (pl != null) {
                    val items = ui.db.playlistItems.filter { it.playlistId == plId }.sortedBy { it.position }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MoPanel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(pl.title, style = MaterialTheme.typography.titleMedium, color = MoText)
                                IconButton(onClick = {
                                    viewModel.deletePlaylist(pl.id)
                                    expandedPlaylistId = null
                                }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = MoDanger)
                                }
                            }
                            items.forEachIndexed { idx, pItem ->
                                val media = mediaMap[pItem.mediaItemId]
                                if (media != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            "${idx + 1}. ${media.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MoText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.openMedia(media.id) }
                                        )
                                        IconButton(onClick = { viewModel.movePlaylistItem(pl.id, media.id, -1) }, enabled = idx > 0) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = MoMuted, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { viewModel.movePlaylistItem(pl.id, media.id, 1) }, enabled = idx < items.lastIndex) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = MoMuted, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { viewModel.removeFromPlaylist(pl.id, media.id) }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove", tint = MoDanger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Watch later list
        item {
            HorizontalDivider(color = MoLine, modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Watch later", style = MaterialTheme.typography.titleLarge, color = MoText)
                Text("${watchlistItems.size}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            }
        }
        if (watchlistItems.isEmpty()) {
            item {
                Text(
                    "Save videos from Home or the player to watch them later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MoMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        } else {
            items(watchlistItems, key = { "wl_${it.id}" }) { media ->
                CompactVideoRow(
                    item = media,
                    channel = channelMap[media.creatorChannelId],
                    viewCount = metricsMap[media.id]?.playbackStarts ?: 0,
                    onClick = { viewModel.openMedia(media.id) },
                    trailing = {
                        IconButton(onClick = { viewModel.toggleWatchlist(media.id) }) {
                            Icon(Icons.Filled.BookmarkRemove, contentDescription = "Remove", tint = MoMuted)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun YouTubeActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MoPanel2,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MoText, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MoText)
        }
    }
}

@Composable
private fun ShelfVideoCard(
    title: String,
    subtitle: String,
    thumbnailKey: String,
    durationSec: Int,
    progressFraction: Float?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MoPanel)
        ) {
            MyOutletImage(modelKeyOrUrl = thumbnailKey, contentDescription = title, modifier = Modifier.fillMaxSize())
            if (durationSec > 0) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        Validation.formatDuration(durationSec),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            if (progressFraction != null && progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    color = MoLiveRed,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }
        Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MoText, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MoMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
