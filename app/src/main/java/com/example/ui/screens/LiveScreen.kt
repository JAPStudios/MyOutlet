package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.EmptyPanel
import com.example.ui.components.YouTubeVideoItem
import com.example.ui.theme.*

@Composable
fun LiveScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    val channelMap = remember(ui.db.creatorChannels) { ui.db.creatorChannels.associateBy { it.id } }
    val mediaMap = remember(ui.db.mediaItems) { ui.db.mediaItems.associateBy { it.id } }
    val metricsMap = remember(ui.db.mediaMetrics) { ui.db.mediaMetrics.associateBy { it.mediaItemId } }
    val memberId = ui.db.activeRole.memberId

    val liveStreams = remember(ui.db.liveStreams, ui.db.mediaItems, ui.selectedRatingFilter, ui.hideUnrated) {
        ui.db.liveStreams
            .filter { it.status == "live" }
            .filter { stream ->
                val media = mediaMap[stream.mediaItemId] ?: return@filter false
                media.status == "published" &&
                    Validation.isMediaRightsCurrent(media) &&
                    Validation.isRatingWithinFilter(media.contentRating, ui.selectedRatingFilter, ui.hideUnrated)
            }
            .sortedByDescending { it.startedAt ?: it.createdAt }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MoBg),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Sensors, contentDescription = null, tint = MoLiveRed, modifier = Modifier.size(20.dp))
                Text("Live now", style = MaterialTheme.typography.titleLarge, color = MoText)
                Text(
                    "· ${liveStreams.size} broadcast${if (liveStreams.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoMuted
                )
            }
        }

        if (liveStreams.isEmpty()) {
            item {
                EmptyPanel(
                    title = "No active broadcasts right now",
                    message = "Start a live broadcast from Studio or check back soon.",
                    icon = { Icon(Icons.Filled.Sensors, contentDescription = null, tint = MoMuted, modifier = Modifier.size(36.dp)) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(liveStreams, key = { it.id }) { stream ->
                val media = mediaMap[stream.mediaItemId] ?: return@items
                val channel = channelMap[stream.creatorChannelId]
                val chatCount = ui.db.liveChatMessages.count { it.liveStreamId == stream.id && it.status == "published" }
                val queueCount = ui.db.songRequests.count { it.liveStreamId == stream.id && it.status == "queued" }
                val isSaved = memberId != null && ui.db.watchlist.any { it.memberId == memberId && it.mediaItemId == media.id }

                Column {
                    YouTubeVideoItem(
                        item = media,
                        channel = channel,
                        viewCount = metricsMap[media.id]?.playbackStarts ?: 0,
                        isLive = true,
                        isSaved = isSaved,
                        onSaveWatchlist = { viewModel.toggleWatchlist(media.id) },
                        onPlayClick = { viewModel.openLiveStream(stream.id) },
                        onChannelClick = { handle -> viewModel.openCreatorProfile(handle) }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.openLiveStream(stream.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = MoChipActive, contentColor = MoChipOnActive),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("watch_live_${stream.id}")
                        ) {
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Watch & chat ($chatCount)")
                        }
                        if (stream.songRequestsEnabled) {
                            FilledTonalButton(
                                onClick = { viewModel.openSongRequests(stream.id) },
                                colors = ButtonDefaults.filledTonalButtonColors(containerColor = MoPanel2, contentColor = MoText),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("request_songs_${stream.id}")
                            ) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MoAccent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Song queue ($queueCount)")
                            }
                        }
                    }
                    HorizontalDivider(color = MoLine)
                }
            }
        }
        item {
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MoPanel,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .testTag("astralsync_schedule_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MoAccent, modifier = Modifier.size(18.dp))
                        Text(
                            "AstralSync broadcast schedule",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MoText
                        )
                    }
                    HorizontalDivider(color = MoLine)
                    ScheduleRow("Daily Shorts", "16:00")
                    ScheduleRow("Daily live stream", "02:00–04:00")
                    ScheduleRow("VOD uploads", "00:00–09:00")
                    ScheduleRow("Edited video", "Sat 12:00")
                    ScheduleRow("AstralSync (TV-Y to TV-G)", "00:00–03:00")
                }
            }
        }
    }
}

@Composable
private fun ScheduleRow(label: String, window: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = MoPanel2
        ) {
            Text(
                window,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MoText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
