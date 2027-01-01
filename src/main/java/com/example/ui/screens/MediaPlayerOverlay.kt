package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.CompactVideoRow
import com.example.ui.components.CreatorAvatar
import com.example.ui.components.MyOutletImage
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
    val channelMap = remember(ui.db.creatorChannels) { ui.db.creatorChannels.associateBy { it.id } }
    val metricsMap = remember(ui.db.mediaMetrics) { ui.db.mediaMetrics.associateBy { it.mediaItemId } }
    val liveStream = liveStreamId?.let { id -> ui.db.liveStreams.firstOrNull { it.id == id && it.status == "live" } }
    val memberId = ui.db.activeRole.memberId

    if (media == null) {
        onDismiss()
        return
    }

    val viewCount = metricsMap[media.id]?.playbackStarts ?: 0
    val likeCount = ui.db.mediaLikes.count { it.mediaItemId == media.id }
    val isLiked = memberId != null && ui.db.mediaLikes.any { it.mediaItemId == media.id && it.memberId == memberId }
    val isSaved = memberId != null && ui.db.watchlist.any { it.mediaItemId == media.id && it.memberId == memberId }
    val isSubscribed = channel != null && memberId != null && ui.db.creatorFollows.any {
        it.memberId == memberId && it.creatorChannelId == channel.id
    }
    val subscriberCount = channel?.let { c -> ui.db.creatorFollows.count { it.creatorChannelId == c.id } } ?: 0
    val isOwnChannel = channel?.memberId == memberId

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
    val upNext = remember(ui.db.mediaItems, media.id) {
        ui.db.mediaItems
            .filter { it.id != media.id && it.status == "published" && Validation.isMediaRightsCurrent(it) }
            .sortedByDescending { it.publishedAt ?: it.submittedAt }
            .take(8)
    }
    val canModerateChat = ui.db.activeRole.isSiteOwner || (memberId != null && channel?.memberId == memberId)

    var commentsExpanded by remember { mutableStateOf(false) }
    var descriptionExpanded by remember { mutableStateOf(false) }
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
            if (media.mediaUrl.isNotBlank()) {
                setMediaItem(ExoMediaItem.fromUri(Uri.parse(media.mediaUrl)))
                prepare()
                if (savedPosSec > 0 && liveStream == null) {
                    seekTo(savedPosSec * 1000L)
                }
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
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky full-width 16:9 YouTube Player with overlaid back chevron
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
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)))
                }
                if (media.mediaUrl.isNotBlank()) {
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
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No playback URL configured for this item yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .testTag("player_close_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White)
                    }
                }
                if (liveStream != null) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MoLiveRed,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                // Title + meta + expandable description
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { descriptionExpanded = !descriptionExpanded }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = media.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MoText
                        )
                        val meta = buildList {
                            if (viewCount > 0) add("$viewCount views")
                            add(Validation.formatRelativeTime(media.publishedAt ?: media.submittedAt))
                            add(media.contentRating)
                            if (media.rightsVerified) add("Verified rights")
                        }.joinToString(" · ")
                        Text(
                            text = if (descriptionExpanded) meta else "$meta  ...more",
                            style = MaterialTheme.typography.bodySmall,
                            color = MoMuted
                        )
                        if (descriptionExpanded && media.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(media.description, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
                        }
                        if (savedPosSec > 0 && liveStream == null) {
                            Text(
                                "Resuming from ${Validation.formatDuration(savedPosSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MoAccent
                            )
                        }
                    }
                }

                // Channel Row + Iconic YouTube White Subscribe Pill
                if (channel != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.openCreatorProfile(channel.handle) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CreatorAvatar(
                                    name = channel.name,
                                    seed = channel.id,
                                    size = 36.dp
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        channel.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MoText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "$subscriberCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MoMuted
                                    )
                                }
                            }
                            if (!isOwnChannel) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("subscribe_button")
                                        .clickable { viewModel.toggleFollow(channel.id) }
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (isSubscribed) MoPanel2 else MoChipActive,
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        ) {
                                            Text(
                                                text = if (isSubscribed) "Subscribed" else "Subscribe",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isSubscribed) MoText else MoChipOnActive,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // YouTube horizontal pill action bar
                item {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            ActionPill(
                                icon = if (isLiked) Icons.Filled.ThumbUp else Icons.Filled.ThumbUpOffAlt,
                                label = "$likeCount",
                                highlighted = isLiked,
                                onClick = { viewModel.toggleLike(media.id) },
                                testTag = "like_button"
                            )
                        }
                        item {
                            ActionPill(
                                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                label = if (isSaved) "Saved" else "Save",
                                highlighted = isSaved,
                                onClick = { viewModel.toggleWatchlist(media.id) },
                                testTag = "watchlist_button"
                            )
                        }
                        item {
                            Box {
                                ActionPill(
                                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    label = "Playlist",
                                    onClick = { showPlaylistMenu = true },
                                    testTag = "add_to_playlist_button"
                                )
                                DropdownMenu(
                                    expanded = showPlaylistMenu,
                                    onDismissRequest = { showPlaylistMenu = false },
                                    containerColor = MoPanel
                                ) {
                                    if (myPlaylists.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("Create a playlist in You tab first", color = MoMuted) },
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
                        }
                        if (liveStream != null && liveStream.songRequestsEnabled) {
                            item {
                                ActionPill(
                                    icon = Icons.Filled.MusicNote,
                                    label = "Request song (${Validation.formatMinorAmount(liveStream.songRequestPriceMinor, liveStream.songRequestCurrency)})",
                                    highlighted = true,
                                    onClick = { viewModel.openSongRequests(liveStream.id) },
                                    testTag = "player_song_request_button"
                                )
                            }
                        }
                        item {
                            ActionPill(
                                icon = Icons.Filled.Flag,
                                label = "Report",
                                onClick = { showReportDialog = true },
                                testTag = "report_media_button"
                            )
                        }
                    }
                }

                // Live Chat panel (YouTube Live Chat style)
                if (liveStream != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MoPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Live chat", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MoText)
                                    Text("${chatMessages.size} · 5 msgs/10s", style = MaterialTheme.typography.labelSmall, color = MoMuted)
                                }
                                HorizontalDivider(color = MoLine)
                                if (chatMessages.isEmpty()) {
                                    Text("Say hello in live chat!", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                                } else {
                                    chatMessages.forEach { msg ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = msg.senderName,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (msg.senderMemberId == liveStream.creatorMemberId) MoAccent else MoMuted
                                                    )
                                                    Text(msg.body, style = MaterialTheme.typography.bodyMedium, color = MoText)
                                                }
                                            }
                                            if (memberId != null && msg.senderMemberId != memberId) {
                                                IconButton(onClick = { reportChatMsgId = msg.id }) {
                                                    Icon(Icons.Filled.Flag, contentDescription = "Report message", tint = MoMuted, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            if (canModerateChat) {
                                                IconButton(onClick = { viewModel.removeChatMessage(msg.id) }) {
                                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove message", tint = MoDanger, modifier = Modifier.size(16.dp))
                                                }
                                                if (msg.senderMemberId != memberId) {
                                                    IconButton(onClick = { banTarget = msg.senderMemberId to msg.senderName }) {
                                                        Icon(Icons.Filled.Block, contentDescription = "Restrict member", tint = MoWarning, modifier = Modifier.size(16.dp))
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
                                        placeholder = { Text(if (memberId == null) "Sign in to chat" else "Chat…", color = MoMuted) },
                                        singleLine = true,
                                        enabled = memberId != null,
                                        shape = RoundedCornerShape(999.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MoLine,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = MoPanel2,
                                            unfocusedContainerColor = MoPanel2,
                                            focusedTextColor = MoText,
                                            unfocusedTextColor = MoText
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("live_chat_input")
                                    )
                                    IconButton(
                                        onClick = { viewModel.sendChat(liveStream.id, chatDraft) { chatDraft = "" } },
                                        enabled = memberId != null && chatDraft.isNotBlank(),
                                        modifier = Modifier.testTag("live_chat_send_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send chat", tint = MoText)
                                    }
                                }
                            }
                        }
                    }
                }

                // Iconic YouTube rounded Comments preview card (tap to expand full drawer inline)
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MoPanel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .clickable { commentsExpanded = !commentsExpanded }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Comments", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MoText)
                                    Text("${publishedComments.size}", style = MaterialTheme.typography.bodyMedium, color = MoMuted)
                                }
                                Icon(
                                    if (commentsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (commentsExpanded) "Collapse comments" else "Expand comments",
                                    tint = MoMuted
                                )
                            }

                            if (!commentsExpanded) {
                                val top = publishedComments.firstOrNull()
                                Text(
                                    text = top?.let { "${it.authorName}: ${it.body}" } ?: "Add a comment…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MoLeadText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = commentDraft,
                                        onValueChange = { if (it.length <= 2000) commentDraft = it },
                                        placeholder = { Text(if (memberId == null) "Sign in to comment" else "Add a comment…", color = MoMuted) },
                                        enabled = memberId != null,
                                        singleLine = true,
                                        shape = RoundedCornerShape(999.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MoLine,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = MoPanel2,
                                            unfocusedContainerColor = MoPanel2,
                                            focusedTextColor = MoText,
                                            unfocusedTextColor = MoText
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("comment_input")
                                    )
                                    IconButton(
                                        onClick = { viewModel.addComment(media.id, commentDraft) { commentDraft = "" } },
                                        enabled = memberId != null && commentDraft.isNotBlank(),
                                        modifier = Modifier.testTag("post_comment_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post comment", tint = MoChipActive)
                                    }
                                }
                                publishedComments.forEach { comment ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${comment.authorName} · ${Validation.formatRelativeTime(comment.createdAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MoMuted
                                            )
                                            if (comment.memberId == memberId) {
                                                Row {
                                                    IconButton(onClick = {
                                                        editingCommentId = comment.id
                                                        editCommentDraft = comment.body
                                                    }) {
                                                        Icon(Icons.Filled.Edit, contentDescription = "Edit comment", tint = MoMuted, modifier = Modifier.size(16.dp))
                                                    }
                                                    IconButton(onClick = { viewModel.deleteComment(comment.id) }) {
                                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete comment", tint = MoDanger, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                        if (editingCommentId == comment.id) {
                                            OutlinedTextField(value = editCommentDraft, onValueChange = { editCommentDraft = it }, modifier = Modifier.fillMaxWidth())
                                            Row {
                                                TextButton(onClick = {
                                                    viewModel.editComment(comment.id, editCommentDraft)
                                                    editingCommentId = null
                                                }) { Text("Save", color = MoAccent) }
                                                TextButton(onClick = { editingCommentId = null }) { Text("Cancel", color = MoMuted) }
                                            }
                                        } else {
                                            Text(comment.body, style = MaterialTheme.typography.bodyMedium, color = MoText)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Up Next feed right underneath comments (classic YouTube Watch flow!)
                if (upNext.isNotEmpty()) {
                    item {
                        Text(
                            text = "Up next",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MoText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    items(upNext, key = { it.id }) { nextItem ->
                        CompactVideoRow(
                            item = nextItem,
                            channel = channelMap[nextItem.creatorChannelId],
                            viewCount = metricsMap[nextItem.id]?.playbackStarts ?: 0,
                            isLive = ui.db.liveStreams.any { it.mediaItemId == nextItem.id && it.status == "live" },
                            onClick = { viewModel.openMedia(nextItem.id) }
                        )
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
                        OutlinedTextField(value = minutesText, onValueChange = { minutesText = it.filter(Char::isDigit) }, label = { Text("Duration (minutes)") }, singleLine = true)
                        OutlinedTextField(value = banReason, onValueChange = { banReason = it }, label = { Text("Reason") })
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.banChatMember(channel.id, targetId, targetName, minutesText.toIntOrNull() ?: 60, banReason)
                            banTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoDanger, contentColor = MoBg)
                    ) { Text("Apply") }
                },
                dismissButton = {
                    TextButton(onClick = { banTarget = null }) { Text("Cancel", color = MoMuted) }
                }
            )
        }
    }
}

@Composable
private fun ActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (highlighted) MoChipActive else MoPanel2,
            modifier = Modifier.height(36.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = label, tint = if (highlighted) MoChipOnActive else MoText, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (highlighted) MoChipOnActive else MoText, maxLines = 1)
            }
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
                                    selectedContainerColor = MoChipActive,
                                    selectedLabelColor = MoChipOnActive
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
                colors = ButtonDefaults.buttonColors(containerColor = MoChipActive, contentColor = MoChipOnActive)
            ) { Text("Submit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MoMuted) }
        }
    )
}
