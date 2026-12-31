package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.data.ReportReasons
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.MyOutletImage
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerOverlay(
    mediaId: String,
    liveStreamId: String?,
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val media = ui.db.mediaItems.firstOrNull { it.id == mediaId }
    val channel = media?.let { m -> ui.db.creatorChannels.firstOrNull { it.id == m.creatorChannelId } }
    val liveStream = liveStreamId?.let { id -> ui.db.liveStreams.firstOrNull { it.id == id && it.status == "live" } }
    val memberId = ui.db.activeRole.memberId

    if (media == null) {
        onDismiss()
        return
    }

    val likeCount = ui.db.mediaLikes.count { it.mediaItemId == media.id }
    val isLiked = memberId != null && ui.db.mediaLikes.any { it.mediaItemId == media.id && it.memberId == memberId }
    val isSaved = memberId != null && ui.db.watchlist.any { it.mediaItemId == media.id && it.memberId == memberId }
    val myPlaylists = remember(ui.db.playlists, memberId) {
        if (memberId == null) emptyList() else ui.db.playlists.filter { it.creatorMemberId == memberId }
    }
    val publishedComments = remember(ui.db.mediaComments, media.id) {
        ui.db.mediaComments.filter { it.mediaItemId == media.id && it.status == "published" }.sortedByDescending { it.createdAt }
    }
    val chatMessages = remember(ui.db.liveChatMessages, liveStream?.id) {
        if (liveStream == null) emptyList()
        else ui.db.liveChatMessages.filter { it.liveStreamId == liveStream.id && it.status == "published" }.sortedBy { it.createdAt }
    }
    val canModerateChat = ui.db.activeRole.isSiteOwner || (memberId != null && channel?.memberId == memberId)

    var commentDraft by remember { mutableStateOf("") }
    var editingCommentId by remember { mutableStateOf<String?>(null) }
    var editCommentDraft by remember { mutableStateOf("") }
    var chatDraft by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var showPlaylistMenu by remember { mutableStateOf(false) }
    var reportChatMsgId by remember { mutableStateOf<String?>(null) }
    var banTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val savedPosSec = remember(media.id, memberId) {
        if (memberId == null) 0
        else ui.db.playbackProgress.firstOrNull { it.memberId == memberId && it.mediaItemId == media.id }?.positionSeconds ?: 0
    }

    val exoPlayer = remember(media.mediaUrl) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(ExoMediaItem.fromUri(Uri.parse(media.mediaUrl)))
            prepare()
            if (savedPosSec > 0 && liveStream == null) {
                seekTo(savedPosSec * 1000L)
            }
            playWhenReady = false
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            val posSec = (exoPlayer.currentPosition / 1000L).toInt()
            val durSec = if (exoPlayer.duration > 0) (exoPlayer.duration / 1000L).toInt() else media.durationSeconds
            if (posSec > 0 && durSec > 0 && liveStream == null) {
                viewModel.recordProgress(media.id, posSec, durSec)
            }
            exoPlayer.release()
        }
    }

    LaunchedEffect(exoPlayer, liveStream) {
        if (liveStream == null) {
            while (true) {
                delay(15_000L)
                if (exoPlayer.isPlaying) {
                    val posSec = (exoPlayer.currentPosition / 1000L).toInt()
                    val durSec = if (exoPlayer.duration > 0) (exoPlayer.duration / 1000L).toInt() else media.durationSeconds
                    if (durSec > 0) viewModel.recordProgress(media.id, posSec, durSec)
                }
            }
        }
    }

    Surface(
        color = MoBg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoNavBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("player_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close player", tint = MoText)
                }
                Text(
                    text = if (liveStream != null) "Live Broadcast" else "Now Playing",
                    style = MaterialTheme.typography.titleMedium,
                    color = MoText,
                    modifier = Modifier.weight(1f)
                )
                if (liveStream != null) {
                    StatusPill("LIVE", containerColor = MoLiveRed, contentColor = Color.White, showDot = true)
                    Spacer(Modifier.width(8.dp))
                }
            }

            // Video / Audio Player viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            ) {
                if (media.contentType == "audio") {
                    MyOutletImage(
                        modelKeyOrUrl = media.thumbnailKey,
                        contentDescription = media.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MoBg.copy(alpha = 0.45f))
                    )
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        }
                    },
                    update = { it.player = exoPlayer },
                    modifier = Modifier.fillMaxSize()
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Media metadata & actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(media.title, style = MaterialTheme.typography.headlineMedium, color = MoText)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (channel != null) {
                                TextButton(
                                    onClick = { viewModel.openCreatorProfile(channel.handle) },
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Text(channel.name, color = MoAccent, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            StatusPill(media.contentRating, containerColor = MoPanel2, contentColor = MoText)
                            if (media.rightsVerified) {
                                StatusPill("Rights verified", containerColor = MoHeroGlow, contentColor = MoAccent)
                            }
                        }
                        if (media.description.isNotBlank()) {
                            Text(media.description, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
                        }
                        if (savedPosSec > 0 && liveStream == null) {
                            Text(
                                "Resuming from ${Validation.formatDuration(savedPosSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MoAccent
                            )
                        }

                        // Action chips row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.toggleLike(media.id) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isLiked) MoAccent else MoPanel2,
                                    contentColor = if (isLiked) MoOnAccent else MoText
                                ),
                                modifier = Modifier.testTag("like_button")
                            ) {
                                Icon(
                                    if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Like media",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("$likeCount")
                            }

                            FilledTonalButton(
                                onClick = { viewModel.toggleWatchlist(media.id) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isSaved) MoHeroGlow else MoPanel2,
                                    contentColor = if (isSaved) MoAccent else MoText
                                ),
                                modifier = Modifier.testTag("watchlist_button")
                            ) {
                                Icon(
                                    if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Save to watchlist",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSaved) "Saved" else "Save")
                            }

                            Box {
                                IconButton(
                                    onClick = { showPlaylistMenu = true },
                                    modifier = Modifier.testTag("add_to_playlist_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add to playlist", tint = MoText)
                                }
                                DropdownMenu(
                                    expanded = showPlaylistMenu,
                                    onDismissRequest = { showPlaylistMenu = false },
                                    containerColor = MoPanel
                                ) {
                                    if (myPlaylists.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Create a playlist in Library first", color = MoMuted) },
                                            onClick = { showPlaylistMenu = false }
                                        )
                                    } else {
                                        myPlaylists.forEach { playlist ->
                                            DropdownMenuItem(
                                                text = { Text(playlist.title, color = MoText) },
                                                onClick = {
                                                    showPlaylistMenu = false
                                                    viewModel.addToPlaylist(playlist.id, media.id)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = { showReportDialog = true },
                                modifier = Modifier.testTag("report_media_button")
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = "Report media", tint = MoMuted)
                            }
                        }

                        if (liveStream != null && liveStream.songRequestsEnabled) {
                            Button(
                                onClick = { viewModel.openSongRequests(liveStream.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("player_song_request_button")
                            ) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Request songs from NoiseGround (${Validation.formatMinorAmount(liveStream.songRequestPriceMinor, liveStream.songRequestCurrency)}/song)")
                            }
                        }
                    }
                }

                // Live Chat section (when viewing an active live stream)
                if (liveStream != null) {
                    item {
                        StudioCard(
                            title = "Live chat",
                            subtitle = "${chatMessages.size} message${if (chatMessages.size == 1) "" else "s"} · Limit 5 messages / 10 seconds"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (chatMessages.isEmpty()) {
                                    Text("No live-chat messages yet.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                                } else {
                                    chatMessages.forEach { msg ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MoInputBg,
                                            border = BorderStroke(1.dp, MoLine),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = msg.senderName,
                                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                            color = if (msg.senderMemberId == liveStream.creatorMemberId) MoAccent else MoText
                                                        )
                                                        Text(
                                                            Validation.formatRelativeTime(msg.createdAt),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MoMuted
                                                        )
                                                    }
                                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
                                                }
                                                if (memberId != null && msg.senderMemberId != memberId) {
                                                    IconButton(onClick = { reportChatMsgId = msg.id }) {
                                                        Icon(Icons.Filled.Flag, contentDescription = "Report message", tint = MoMuted, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                if (canModerateChat) {
                                                    IconButton(onClick = { viewModel.removeChatMessage(msg.id) }) {
                                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove message", tint = MoDanger, modifier = Modifier.size(18.dp))
                                                    }
                                                    if (msg.senderMemberId != memberId) {
                                                        IconButton(onClick = { banTarget = msg.senderMemberId to msg.senderName }) {
                                                            Icon(Icons.Filled.Block, contentDescription = "Timeout or ban member", tint = MoWarning, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = chatDraft,
                                        onValueChange = { if (it.length <= 500) chatDraft = it },
                                        placeholder = {
                                            Text(
                                                if (memberId == null) "Sign in to join chat" else "Send a message…",
                                                color = MoMuted
                                            )
                                        },
                                        singleLine = true,
                                        enabled = memberId != null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("live_chat_input"),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MoAccent,
                                            unfocusedBorderColor = MoLine,
                                            focusedContainerColor = MoInputBg,
                                            unfocusedContainerColor = MoInputBg,
                                            focusedTextColor = MoText,
                                            unfocusedTextColor = MoText
                                        )
                                    )
                                    IconButton(
                                        onClick = {
                                            viewModel.sendChat(liveStream.id, chatDraft) { chatDraft = "" }
                                        },
                                        enabled = memberId != null && chatDraft.isNotBlank(),
                                        modifier = Modifier.testTag("live_chat_send_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat", tint = MoAccent)
                                    }
                                }
                            }
                        }
                    }
                }

                // Comments section
                item {
                    StudioCard(
                        title = "Comments (${publishedComments.size})",
                        subtitle = "Edits return to pending review for channel or site moderation."
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = commentDraft,
                                    onValueChange = { if (it.length <= 2000) commentDraft = it },
                                    placeholder = {
                                        Text(
                                            if (memberId == null) "Sign in to post a comment" else "Add a comment…",
                                            color = MoMuted
                                        )
                                    },
                                    enabled = memberId != null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("comment_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MoAccent,
                                        unfocusedBorderColor = MoLine,
                                        focusedContainerColor = MoInputBg,
                                        unfocusedContainerColor = MoInputBg,
                                        focusedTextColor = MoText,
                                        unfocusedTextColor = MoText
                                    )
                                )
                                Button(
                                    onClick = {
                                        viewModel.addComment(media.id, commentDraft) { commentDraft = "" }
                                    },
                                    enabled = memberId != null && commentDraft.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
                                    modifier = Modifier.testTag("post_comment_button")
                                ) {
                                    Text("Post")
                                }
                            }

                            if (publishedComments.isEmpty()) {
                                Text("No published comments yet.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                            } else {
                                publishedComments.forEach { comment ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MoInputBg,
                                        border = BorderStroke(1.dp, MoLine),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "${comment.authorName} · ${Validation.formatRelativeTime(comment.createdAt)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MoAccent
                                                )
                                                if (comment.memberId == memberId) {
                                                    Row {
                                                        IconButton(onClick = {
                                                            editingCommentId = comment.id
                                                            editCommentDraft = comment.body
                                                        }) {
                                                            Icon(Icons.Filled.Edit, contentDescription = "Edit comment", tint = MoMuted, modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(onClick = { viewModel.deleteComment(comment.id) }) {
                                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete comment", tint = MoDanger, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                            if (editingCommentId == comment.id) {
                                                OutlinedTextField(
                                                    value = editCommentDraft,
                                                    onValueChange = { editCommentDraft = it },
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Button(onClick = {
                                                        viewModel.editComment(comment.id, editCommentDraft)
                                                        editingCommentId = null
                                                    }) { Text("Save") }
                                                    TextButton(onClick = { editingCommentId = null }) { Text("Cancel") }
                                                }
                                            } else {
                                                Text(comment.body, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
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

    if (showReportDialog) {
        ReasonPickerDialog(
            title = "Report media",
            reasons = ReportReasons.content,
            includeDetails = true,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                viewModel.reportContent(media.id, reason, details)
            }
        )
    }

    reportChatMsgId?.let { msgId ->
        ReasonPickerDialog(
            title = "Report live-chat message",
            reasons = ReportReasons.liveChat,
            includeDetails = false,
            onDismiss = { reportChatMsgId = null },
            onSubmit = { reason, _ ->
                reportChatMsgId = null
                viewModel.reportChatMessage(msgId, reason)
            }
        )
    }

    banTarget?.let { (targetId, targetName) ->
        if (channel != null) {
            var minutesText by remember { mutableStateOf("60") }
            var banReason by remember { mutableStateOf("Chat guideline violation") }
            AlertDialog(
                onDismissRequest = { banTarget = null },
                containerColor = MoPanel,
                title = { Text("Restrict $targetName", color = MoText) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter 1–43,200 minutes for a timeout, or 0 for a permanent ban.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                        OutlinedTextField(
                            value = minutesText,
                            onValueChange = { minutesText = it.filter(Char::isDigit) },
                            label = { Text("Duration (minutes)") },
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = banReason,
                            onValueChange = { banReason = it },
                            label = { Text("Reason") }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val mins = minutesText.toIntOrNull() ?: 60
                            viewModel.banChatMember(channel.id, targetId, targetName, mins, banReason)
                            banTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoDanger, contentColor = MoBg)
                    ) { Text("Apply restriction") }
                },
                dismissButton = {
                    TextButton(onClick = { banTarget = null }) { Text("Cancel", color = MoMuted) }
                }
            )
        }
    }
}

@Composable
private fun ReasonPickerDialog(
    title: String,
    reasons: List<String>,
    includeDetails: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var selected by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoPanel,
        title = { Text(title, color = MoText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                reasons.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { reason ->
                            FilterChip(
                                selected = selected == reason,
                                onClick = { selected = reason },
                                label = { Text(reason.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoAccent,
                                    selectedLabelColor = MoOnAccent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (includeDetails) {
                    OutlinedTextField(
                        value = details,
                        onValueChange = { if (it.length <= 2000) details = it },
                        label = { Text("Details (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selected, details) },
                colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)
            ) { Text("Submit report") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MoMuted) }
        }
    )
}
