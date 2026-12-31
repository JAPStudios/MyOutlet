package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.example.data.ContentRatings
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.EmptyPanel
import com.example.ui.components.YouTubeVideoItem
import com.example.ui.theme.*

@Composable
fun DiscoverScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var showRatingMenu by remember { mutableStateOf(false) }

    val channelMap = remember(ui.db.creatorChannels) { ui.db.creatorChannels.associateBy { it.id } }
    val metricsMap = remember(ui.db.mediaMetrics) { ui.db.mediaMetrics.associateBy { it.mediaItemId } }
    val memberId = ui.db.activeRole.memberId

    val progressMap = remember(ui.db.playbackProgress, memberId) {
        if (memberId == null) emptyMap()
        else ui.db.playbackProgress
            .filter { it.memberId == memberId && !it.completed }
            .associate { it.mediaItemId to (it.positionSeconds.toFloat() / it.durationSeconds.coerceAtLeast(1)) }
    }

    val liveMediaIds = remember(ui.db.liveStreams) {
        ui.db.liveStreams.filter { it.status == "live" }.map { it.mediaItemId }.toSet()
    }

    val categories = remember(ui.db.mediaItems) {
        listOf("All", "Live", "Video", "Audio") +
            ui.db.mediaItems.filter { it.status == "published" }.map { it.category }.distinct().filter { it != "Live" }
    }

    val feedItems = remember(
        ui.db.mediaItems,
        ui.searchQuery,
        selectedCategory,
        ui.selectedRatingFilter,
        ui.hideUnrated,
        liveMediaIds
    ) {
        val term = ui.searchQuery.trim().lowercase()
        ui.db.mediaItems
            .filter { it.status == "published" && Validation.isMediaRightsCurrent(it) }
            .filter { Validation.isRatingWithinFilter(it.contentRating, ui.selectedRatingFilter, ui.hideUnrated) }
            .filter { item ->
                when (selectedCategory) {
                    "All" -> true
                    "Live" -> item.id in liveMediaIds
                    "Video" -> item.contentType == "video"
                    "Audio" -> item.contentType == "audio"
                    else -> item.category.equals(selectedCategory, ignoreCase = true)
                }
            }
            .filter { item ->
                if (term.isEmpty()) true
                else {
                    item.title.lowercase().contains(term) ||
                        item.description.lowercase().contains(term) ||
                        item.category.lowercase().contains(term) ||
                        item.tags.any { it.contains(term) } ||
                        (channelMap[item.creatorChannelId]?.name?.lowercase()?.contains(term) == true)
                }
            }
            .sortedWith(
                compareByDescending<com.example.data.MediaItem> { it.id in liveMediaIds }
                    .thenByDescending { it.publishedAt ?: it.submittedAt }
            )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(MoBg)) {
        val columns = when {
            maxWidth >= 960.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Iconic YouTube horizontal chip bar directly under TopAppBar
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MoBg)
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(categories) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) MoChipActive else MoPanel2,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .testTag("category_chip_${cat.lowercase().replace(' ', '_')}")
                            .clickable { selectedCategory = cat }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MoChipOnActive else MoText,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Compact Rating preference chip
                item {
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (ui.selectedRatingFilter != "all") MoHeroGlow else MoPanel2,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .testTag("rating_filter_chip")
                                .clickable { showRatingMenu = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = "Rating filter",
                                    tint = if (ui.selectedRatingFilter != "all") MoAccent else MoText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (ui.selectedRatingFilter == "all") "Rating" else ui.selectedRatingFilter,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (ui.selectedRatingFilter != "all") MoAccent else MoText
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showRatingMenu,
                            onDismissRequest = { showRatingMenu = false },
                            containerColor = MoPanel
                        ) {
                            ContentRatings.filterOptions.forEach { opt ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (opt == "all") "All ratings" else "Max: $opt",
                                            color = if (opt == ui.selectedRatingFilter) MoAccent else MoText
                                        )
                                    },
                                    onClick = {
                                        showRatingMenu = false
                                        viewModel.updateRatingFilter(opt)
                                    }
                                )
                            }
                            HorizontalDivider(color = MoLine)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (ui.hideUnrated) "Show unrated" else "Hide unrated",
                                        color = MoText
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (ui.hideUnrated) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        tint = MoMuted
                                    )
                                },
                                onClick = {
                                    showRatingMenu = false
                                    viewModel.updateHideUnrated(!ui.hideUnrated)
                                }
                            )
                        }
                    }
                }
            }

            if (feedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    EmptyPanel(
                        title = "No videos found",
                        message = "Try another category, search term, or rating filter.",
                        icon = {
                            Icon(Icons.Filled.SearchOff, contentDescription = null, tint = MoMuted, modifier = Modifier.size(32.dp))
                        }
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (columns == 1) {
                        items(feedItems, key = { it.id }) { item ->
                            val isSaved = memberId != null && ui.db.watchlist.any { it.memberId == memberId && it.mediaItemId == item.id }
                            YouTubeVideoItem(
                                item = item,
                                channel = channelMap[item.creatorChannelId],
                                viewCount = metricsMap[item.id]?.playbackStarts ?: 0,
                                isLive = item.id in liveMediaIds,
                                progressFraction = progressMap[item.id],
                                isSaved = isSaved,
                                onSaveWatchlist = { viewModel.toggleWatchlist(item.id) },
                                onPlayClick = { viewModel.openMedia(item.id) },
                                onChannelClick = { handle -> viewModel.openCreatorProfile(handle) }
                            )
                        }
                    } else {
                        val rows = feedItems.chunked(columns)
                        items(rows) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { item ->
                                    val isSaved = memberId != null && ui.db.watchlist.any { it.memberId == memberId && it.mediaItemId == item.id }
                                    YouTubeVideoItem(
                                        item = item,
                                        channel = channelMap[item.creatorChannelId],
                                        viewCount = metricsMap[item.id]?.playbackStarts ?: 0,
                                        isLive = item.id in liveMediaIds,
                                        progressFraction = progressMap[item.id],
                                        isSaved = isSaved,
                                        onSaveWatchlist = { viewModel.toggleWatchlist(item.id) },
                                        onPlayClick = { viewModel.openMedia(item.id) },
                                        onChannelClick = { handle -> viewModel.openCreatorProfile(handle) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
