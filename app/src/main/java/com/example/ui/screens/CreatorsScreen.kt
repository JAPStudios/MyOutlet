package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.EmptyPanel
import com.example.ui.components.MyOutletImage
import com.example.ui.components.YouTubeVideoItem
import com.example.ui.theme.*

/**
 * YouTube-style Subscriptions screen:
 * Top circular channel avatar strip + "All" toggle + full-bleed edge-to-edge video feed from followed channels!
 */
@Composable
fun CreatorsScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    val memberId = ui.db.activeRole.memberId
    val channelMap = remember(ui.db.creatorChannels) { ui.db.creatorChannels.associateBy { it.id } }
    val metricsMap = remember(ui.db.mediaMetrics) { ui.db.mediaMetrics.associateBy { it.mediaItemId } }
    val liveMediaIds = remember(ui.db.liveStreams) {
        ui.db.liveStreams.filter { it.status == "live" }.map { it.mediaItemId }.toSet()
    }

    var selectedChannelId by remember { mutableStateOf<String?>(null) }
    var showAllDirectory by remember { mutableStateOf(false) }

    val followedIds = remember(ui.db.creatorFollows, memberId) {
        if (memberId == null) emptySet()
        else ui.db.creatorFollows.filter { it.memberId == memberId }.map { it.creatorChannelId }.toSet()
    }

    val stripChannels = remember(ui.db.creatorChannels, followedIds) {
        // Show subscribed channels first, then other channels so guest/new users see channels immediately
        ui.db.creatorChannels.sortedByDescending { it.id in followedIds }
    }

    val feedItems = remember(ui.db.mediaItems, selectedChannelId, followedIds, ui.selectedRatingFilter, ui.hideUnrated) {
        ui.db.mediaItems
            .filter { it.status == "published" && Validation.isMediaRightsCurrent(it) }
            .filter { Validation.isRatingWithinFilter(it.contentRating, ui.selectedRatingFilter, ui.hideUnrated) }
            .filter { item ->
                when {
                    selectedChannelId != null -> item.creatorChannelId == selectedChannelId
                    followedIds.isNotEmpty() -> item.creatorChannelId in followedIds
                    else -> true
                }
            }
            .sortedByDescending { it.publishedAt ?: it.submittedAt }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MoBg),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Iconic YouTube horizontal channel avatar strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(stripChannels, key = { it.id }) { ch ->
                        val selected = selectedChannelId == ch.id
                        val isFollowed = ch.id in followedIds
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(64.dp)
                                .testTag("creator_avatar_${ch.handle}")
                                .clickable {
                                    selectedChannelId = if (selected) null else ch.id
                                    showAllDirectory = false
                                }
                        ) {
                            Box(modifier = Modifier.size(56.dp)) {
                                MyOutletImage(
                                    modelKeyOrUrl = ch.avatarKey,
                                    contentDescription = ch.name,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(MoPanel2)
                                        .then(
                                            if (selected) Modifier.border(2.dp, MoChipActive, CircleShape)
                                            else Modifier
                                        )
                                )
                                if (isFollowed) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(MoBg)
                                            .padding(2.dp)
                                            .clip(CircleShape)
                                            .background(MoAccent)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MoText else MoMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { showAllDirectory = !showAllDirectory },
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("subscriptions_all_button")
                ) {
                    Text(
                        text = if (showAllDirectory) "Feed" else "All",
                        color = Color(0xFF3EA6FF),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            HorizontalDivider(color = MoLine, modifier = Modifier.padding(top = 6.dp))
        }

        if (showAllDirectory) {
            items(ui.db.creatorChannels.sortedBy { it.name }, key = { "dir_${it.id}" }) { ch ->
                val isFollowing = ch.id in followedIds
                val isOwn = ch.memberId == memberId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openCreatorProfile(ch.handle) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MyOutletImage(
                        modelKeyOrUrl = ch.avatarKey,
                        contentDescription = ch.name,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MoPanel2)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ch.name, style = MaterialTheme.typography.titleMedium, color = MoText)
                        Text("@${ch.handle}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                    }
                    if (!isOwn) {
                        Button(
                            onClick = { viewModel.toggleFollow(ch.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MoPanel2 else MoChipActive,
                                contentColor = if (isFollowing) MoText else MoChipOnActive
                            ),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("follow_button_${ch.handle}")
                        ) {
                            Text(if (isFollowing) "Subscribed" else "Subscribe", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            // Filter pills (Today / All / Videos / Live)
            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedChannelId == null) MoChipActive else MoPanel2,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clickable { selectedChannelId = null }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                Text(
                                    if (followedIds.isNotEmpty()) "Subscribed" else "All channels",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selectedChannelId == null) MoChipOnActive else MoText
                                )
                            }
                        }
                    }
                    selectedChannelId?.let { id ->
                        channelMap[id]?.let { ch ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MoChipActive,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(32.dp)
                                        .clickable { viewModel.openCreatorProfile(ch.handle) }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Text("View ${ch.name}", style = MaterialTheme.typography.labelLarge, color = MoChipOnActive)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (feedItems.isEmpty()) {
                item {
                    EmptyPanel(
                        title = "No videos yet",
                        message = "Subscribe to creator channels to see their latest uploads here.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(feedItems, key = { it.id }) { item ->
                    val isSaved = memberId != null && ui.db.watchlist.any { it.memberId == memberId && it.mediaItemId == item.id }
                    YouTubeVideoItem(
                        item = item,
                        channel = channelMap[item.creatorChannelId],
                        viewCount = metricsMap[item.id]?.playbackStarts ?: 0,
                        isLive = item.id in liveMediaIds,
                        isSaved = isSaved,
                        onSaveWatchlist = { viewModel.toggleWatchlist(item.id) },
                        onPlayClick = { viewModel.openMedia(item.id) },
                        onChannelClick = { handle -> viewModel.openCreatorProfile(handle) }
                    )
                }
            }
        }
    }
}

@Composable
fun CreatorProfileOverlay(
    handle: String,
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val channel = ui.db.creatorChannels.firstOrNull { it.handle == handle }
    if (channel == null) {
        onDismiss()
        return
    }
    val memberId = ui.db.activeRole.memberId
    val isFollowing = memberId != null && ui.db.creatorFollows.any {
        it.memberId == memberId && it.creatorChannelId == channel.id
    }
    val isOwnChannel = channel.memberId == memberId
    val followersCount = ui.db.creatorFollows.count { it.creatorChannelId == channel.id }
    val metricsMap = remember(ui.db.mediaMetrics) { ui.db.mediaMetrics.associateBy { it.mediaItemId } }
    val liveMediaIds = remember(ui.db.liveStreams) {
        ui.db.liveStreams.filter { it.status == "live" }.map { it.mediaItemId }.toSet()
    }

    val mediaList = remember(ui.db.mediaItems, channel.id, ui.selectedRatingFilter, ui.hideUnrated) {
        ui.db.mediaItems
            .filter { it.creatorChannelId == channel.id && it.status == "published" && Validation.isMediaRightsCurrent(it) }
            .filter { Validation.isRatingWithinFilter(it.contentRating, ui.selectedRatingFilter, ui.hideUnrated) }
            .sortedByDescending { it.publishedAt ?: it.submittedAt }
    }

    Surface(
        color = MoBg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // YouTube Channel Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    MyOutletImage(
                        modelKeyOrUrl = channel.bannerKey,
                        contentDescription = "${channel.name} banner",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent)))
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                }
            }

            // Channel Header + Full-width YouTube Subscribe Button
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MyOutletImage(
                            modelKeyOrUrl = channel.avatarKey,
                            contentDescription = "${channel.name} avatar",
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MoPanel2)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(channel.name, style = MaterialTheme.typography.headlineMedium, color = MoText)
                            Text("@${channel.handle}", style = MaterialTheme.typography.bodySmall, color = MoText)
                            Text(
                                "$followersCount subscribers · ${mediaList.size} videos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MoMuted
                            )
                        }
                    }

                    if (channel.description.isNotBlank()) {
                        Text(channel.description, style = MaterialTheme.typography.bodyMedium, color = MoMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    if (channel.websiteUrl.isNotBlank()) {
                        Text(channel.websiteUrl, style = MaterialTheme.typography.bodySmall, color = Color(0xFF3EA6FF))
                    }

                    if (!isOwnChannel) {
                        Button(
                            onClick = { viewModel.toggleFollow(channel.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MoPanel2 else MoChipActive,
                                contentColor = if (isFollowing) MoText else MoChipOnActive
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (isFollowing) "Subscribed" else "Subscribe",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
                HorizontalDivider(color = MoLine)
            }

            if (mediaList.isEmpty()) {
                item {
                    EmptyPanel(
                        title = "No published videos",
                        message = "This channel has no verified worldwide items matching your rating preference.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(mediaList, key = { it.id }) { item ->
                    val isSaved = memberId != null && ui.db.watchlist.any { it.memberId == memberId && it.mediaItemId == item.id }
                    YouTubeVideoItem(
                        item = item,
                        channel = channel,
                        viewCount = metricsMap[item.id]?.playbackStarts ?: 0,
                        isLive = item.id in liveMediaIds,
                        isSaved = isSaved,
                        onSaveWatchlist = { viewModel.toggleWatchlist(item.id) },
                        onPlayClick = { viewModel.openMedia(item.id) }
                    )
                }
            }
        }
    }
}
