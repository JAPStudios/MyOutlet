package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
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
import com.example.ui.components.MediaCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

@Composable
fun LiveScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    val channelMap = remember(ui.db.creatorChannels) {
        ui.db.creatorChannels.associateBy { it.id }
    }
    val mediaMap = remember(ui.db.mediaItems) {
        ui.db.mediaItems.associateBy { it.id }
    }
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
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = "Live now",
                subtitle = "Approved broadcasts with verified worldwide rights and live chat."
            )
        }

        if (liveStreams.isEmpty()) {
            item {
                EmptyPanel(
                    title = "No active broadcasts right now",
                    message = "Start a live broadcast from Creator Studio or check back soon.",
                    icon = { Icon(Icons.Filled.Sensors, contentDescription = null, tint = MoMuted, modifier = Modifier.size(36.dp)) }
                )
            }
        } else {
            items(liveStreams, key = { it.id }) { stream ->
                val media = mediaMap[stream.mediaItemId] ?: return@items
                val channel = channelMap[stream.creatorChannelId]
                val chatCount = ui.db.liveChatMessages.count { it.liveStreamId == stream.id && it.status == "published" }
                val queueCount = ui.db.songRequests.count { it.liveStreamId == stream.id && it.status == "queued" }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaCard(
                        item = media,
                        channel = channel,
                        isLive = true,
                        onPlayClick = { viewModel.openLiveStream(stream.id) },
                        onChannelClick = { handle -> viewModel.openCreatorProfile(handle) }
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MoPanel,
                        border = BorderStroke(1.dp, MoLine),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(stream.protocol, containerColor = MoPanel2, contentColor = MoAccent)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = MoMuted, modifier = Modifier.size(14.dp))
                                    Text("$chatCount chat", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                                }
                                if (stream.songRequestsEnabled) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MoAccent, modifier = Modifier.size(14.dp))
                                        Text(
                                            "${Validation.formatMinorAmount(stream.songRequestPriceMinor, stream.songRequestCurrency)} · $queueCount queued",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MoAccent
                                        )
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.openLiveStream(stream.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("watch_live_${stream.id}")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Watch & chat")
                                }
                                if (stream.songRequestsEnabled) {
                                    OutlinedButton(
                                        onClick = { viewModel.openSongRequests(stream.id) },
                                        border = BorderStroke(1.dp, MoLine),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MoText),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("request_songs_${stream.id}")
                                    ) {
                                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MoAccent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Request song")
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
