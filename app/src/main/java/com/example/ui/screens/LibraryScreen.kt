package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SessionRole
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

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
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyPanel(
                title = "Sign in to view your library",
                message = "Switch to Member, Creator, or Site owner from the top bar to access continue watching, watchlist, playlists, followed channels, and notifications.",
                icon = { Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = MoAccent, modifier = Modifier.size(36.dp)) }
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { viewModel.switchRole(SessionRole.MEMBER) },
                colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)
            ) {
                Text("Sign in as Member")
            }
        }
        return
    }

    val mediaMap = remember(ui.db.mediaItems) { ui.db.mediaItems.associateBy { it.id } }
    val channelMap = remember(ui.db.creatorChannels) { ui.db.creatorChannels.associateBy { it.id } }

    val continueWatching = remember(ui.db.playbackProgress, ui.db.mediaItems, memberId) {
        ui.db.playbackProgress
            .filter { it.memberId == memberId && !it.completed && it.positionSeconds > 0 }
            .sortedByDescending { it.lastPlayedAt }
            .mapNotNull { progress ->
                val media = mediaMap[progress.mediaItemId] ?: return@mapNotNull null
                if (media.status != "published" || media.contentType == "livestream") return@mapNotNull null
                progress to media
            }
    }

    val watchlistItems = remember(ui.db.watchlist, ui.db.mediaItems, memberId) {
        ui.db.watchlist
            .filter { it.memberId == memberId }
            .sortedByDescending { it.savedAt }
            .mapNotNull { mediaMap[it.mediaItemId]?.takeIf { m -> m.status == "published" } }
    }

    val followedChannelIds = remember(ui.db.creatorFollows, memberId) {
        ui.db.creatorFollows.filter { it.memberId == memberId }.map { it.creatorChannelId }.toSet()
    }
    val followedChannels = remember(ui.db.creatorChannels, followedChannelIds) {
        ui.db.creatorChannels.filter { it.id in followedChannelIds }
    }
    val followingFeed = remember(ui.db.mediaItems, followedChannelIds) {
        ui.db.mediaItems
            .filter { it.creatorChannelId in followedChannelIds && it.status == "published" && Validation.isMediaRightsCurrent(it) }
            .sortedByDescending { it.publishedAt ?: it.submittedAt }
    }

    val myPlaylists = remember(ui.db.playlists, memberId) {
        ui.db.playlists.filter { it.creatorMemberId == memberId }.sortedByDescending { it.updatedAt }
    }

    val myNotifications = remember(ui.db.notifications, memberId) {
        ui.db.notifications.filter { it.recipientMemberId == memberId }.sortedByDescending { it.createdAt }
    }

    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }
    var newPlaylistTitle by remember { mutableStateOf("") }
    var newPlaylistDesc by remember { mutableStateOf("") }
    var newPlaylistVisibility by remember { mutableStateOf("public") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SectionHeader(
                title = "Your library",
                subtitle = "Saved media, continue watching, playlists, followed channels and notifications."
            )
        }

        // Continue watching
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Continue watching", style = MaterialTheme.typography.titleLarge, color = MoText)
                if (continueWatching.isEmpty()) {
                    Text("No in-progress playback yet.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                } else {
                    continueWatching.forEach { (prog, media) ->
                        val fraction = prog.positionSeconds.toFloat() / prog.durationSeconds.coerceAtLeast(1)
                        MediaCard(
                            item = media,
                            channel = channelMap[media.creatorChannelId],
                            progressFraction = fraction,
                            onPlayClick = { viewModel.openMedia(media.id) }
                        )
                    }
                }
            }
        }

        // Watchlist
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Watchlist (${watchlistItems.size})", style = MaterialTheme.typography.titleLarge, color = MoText)
                if (watchlistItems.isEmpty()) {
                    Text("Save videos or audio from the player to keep them here.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                } else {
                    watchlistItems.forEach { media ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MoPanel,
                                border = BorderStroke(1.dp, MoLine),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.openMedia(media.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MyOutletImage(
                                        modelKeyOrUrl = media.thumbnailKey,
                                        contentDescription = media.title,
                                        modifier = Modifier.size(width = 88.dp, height = 50.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(media.title, style = MaterialTheme.typography.titleMedium, color = MoText, maxLines = 1)
                                        Text(
                                            "${channelMap[media.creatorChannelId]?.name ?: "Creator"} · ${media.contentRating}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MoMuted
                                        )
                                    }
                                    IconButton(onClick = { viewModel.toggleWatchlist(media.id) }) {
                                        Icon(Icons.Filled.BookmarkRemove, contentDescription = "Remove from watchlist", tint = MoMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Following channels & feed
        item {
            StudioCard(title = "Following (${followedChannels.size})") {
                if (followedChannels.isEmpty()) {
                    Text("Follow channels on the Creators tab to build your feed.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                } else {
                    followedChannels.forEach { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openCreatorProfile(ch.handle) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(ch.name, style = MaterialTheme.typography.titleMedium, color = MoText)
                                Text("@${ch.handle}", style = MaterialTheme.typography.bodySmall, color = MoAccent)
                            }
                            TextButton(onClick = { viewModel.toggleFollow(ch.id) }) {
                                Text("Unfollow", color = MoMuted)
                            }
                        }
                    }
                    if (followingFeed.isNotEmpty()) {
                        HorizontalDivider(color = MoLine, modifier = Modifier.padding(vertical = 4.dp))
                        Text("Recent from followed channels", style = MaterialTheme.typography.labelLarge, color = MoAccent)
                        followingFeed.take(4).forEach { media ->
                            TextButton(
                                onClick = { viewModel.openMedia(media.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "${media.title} — ${channelMap[media.creatorChannelId]?.name ?: ""}",
                                    color = MoText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MoAccent)
                            }
                        }
                    }
                }
            }
        }

        // Playlists
        item {
            StudioCard(title = "My playlists (${myPlaylists.size})") {
                OutlinedTextField(
                    value = newPlaylistTitle,
                    onValueChange = { newPlaylistTitle = it },
                    label = { Text("Playlist title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPlaylistDesc,
                    onValueChange = { newPlaylistDesc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("public", "unlisted", "private").forEach { vis ->
                        FilterChip(
                            selected = newPlaylistVisibility == vis,
                            onClick = { newPlaylistVisibility = vis },
                            label = { Text(vis.replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MoAccent,
                                selectedLabelColor = MoOnAccent
                            )
                        )
                    }
                }
                Button(
                    onClick = {
                        viewModel.createPlaylist(newPlaylistTitle, newPlaylistDesc, newPlaylistVisibility) {
                            newPlaylistTitle = ""
                            newPlaylistDesc = ""
                        }
                    },
                    enabled = newPlaylistTitle.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Text("Create playlist")
                }

                myPlaylists.forEach { playlist ->
                    val items = ui.db.playlistItems
                        .filter { it.playlistId == playlist.id }
                        .sortedBy { it.position }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MoInputBg,
                        border = BorderStroke(1.dp, if (selectedPlaylistId == playlist.id) MoAccent else MoLine),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPlaylistId = if (selectedPlaylistId == playlist.id) null else playlist.id
                            }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(playlist.title, style = MaterialTheme.typography.titleMedium, color = MoText)
                                    Text(
                                        "${playlist.visibility.replaceFirstChar { it.uppercase() }} · ${items.size} item${if (items.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MoMuted
                                    )
                                }
                                IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete playlist", tint = MoDanger)
                                }
                            }
                            if (selectedPlaylistId == playlist.id) {
                                if (items.isEmpty()) {
                                    Text("No items yet. Use the playlist button inside any media player.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                                } else {
                                    items.forEachIndexed { idx, pItem ->
                                        val media = mediaMap[pItem.mediaItemId]
                                        if (media != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    "${idx + 1}. ${media.title}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MoLeadText,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { viewModel.openMedia(media.id) }
                                                )
                                                IconButton(
                                                    onClick = { viewModel.movePlaylistItem(playlist.id, media.id, -1) },
                                                    enabled = idx > 0
                                                ) {
                                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = MoMuted, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(
                                                    onClick = { viewModel.movePlaylistItem(playlist.id, media.id, 1) },
                                                    enabled = idx < items.lastIndex
                                                ) {
                                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = MoMuted, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { viewModel.removeFromPlaylist(playlist.id, media.id) }) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Remove from playlist", tint = MoDanger, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Notifications
        item {
            val unread = myNotifications.count { it.readAt == null }
            StudioCard(
                title = "Notifications ($unread unread)",
                subtitle = "Follows, comments, song requests, and live broadcast alerts."
            ) {
                if (unread > 0) {
                    TextButton(onClick = viewModel::markAllNotificationsRead) {
                        Text("Mark all read", color = MoAccent)
                    }
                }
                if (myNotifications.isEmpty()) {
                    Text("No notifications yet.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                } else {
                    myNotifications.forEach { n ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (n.readAt == null) MoHeroGlow.copy(alpha = 0.45f) else MoInputBg,
                            border = BorderStroke(1.dp, if (n.readAt == null) MoAccent.copy(alpha = 0.4f) else MoLine),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.markNotificationRead(n.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = when (n.type) {
                                        "new_follower" -> Icons.Filled.PersonAdd
                                        "new_comment" -> Icons.Filled.ChatBubble
                                        "song_request" -> Icons.Filled.MusicNote
                                        else -> Icons.Filled.Sensors
                                    },
                                    contentDescription = null,
                                    tint = if (n.readAt == null) MoAccent else MoMuted,
                                    modifier = Modifier.size(18.dp)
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
}
