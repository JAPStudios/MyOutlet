package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.EmptyPanel
import com.example.ui.components.MediaCard
import com.example.ui.components.MyOutletImage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun CreatorsScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    val memberId = ui.db.activeRole.memberId

    val filteredChannels = remember(ui.db.creatorChannels, ui.creatorSearchQuery) {
        val term = ui.creatorSearchQuery.trim().lowercase().removePrefix("@")
        ui.db.creatorChannels
            .filter { ch ->
                term.isEmpty() ||
                    ch.name.lowercase().contains(term) ||
                    ch.handle.lowercase().contains(term) ||
                    ch.description.lowercase().contains(term)
            }
            .sortedBy { it.name }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Creator channels",
                subtitle = "Explore the independent channels publishing on MyOutlet."
            )
        }

        item {
            OutlinedTextField(
                value = ui.creatorSearchQuery,
                onValueChange = viewModel::updateCreatorSearch,
                placeholder = { Text("Search channel names, @handles or topics", color = MoMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MoMuted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MoAccent,
                    unfocusedBorderColor = MoLine,
                    focusedContainerColor = MoInputBg,
                    unfocusedContainerColor = MoInputBg,
                    focusedTextColor = MoText,
                    unfocusedTextColor = MoText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("creator_search_input")
            )
        }

        if (filteredChannels.isEmpty()) {
            item {
                EmptyPanel(
                    title = "No matching creators",
                    message = "Try searching with a different channel name or handle.",
                    icon = { Icon(Icons.Filled.Groups, contentDescription = null, tint = MoMuted, modifier = Modifier.size(32.dp)) }
                )
            }
        } else {
            items(filteredChannels, key = { it.id }) { channel ->
                val isFollowing = memberId != null && ui.db.creatorFollows.any {
                    it.memberId == memberId && it.creatorChannelId == channel.id
                }
                val isOwnChannel = channel.memberId == memberId
                val mediaCount = ui.db.mediaItems.count {
                    it.creatorChannelId == channel.id && it.status == "published" && Validation.isMediaRightsCurrent(it)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MoPanel,
                    border = BorderStroke(1.dp, MoLine),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creator_card_${channel.handle}")
                        .clickable { viewModel.openCreatorProfile(channel.handle) }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .background(MoPanel2)
                        ) {
                            MyOutletImage(
                                modelKeyOrUrl = channel.bannerKey,
                                contentDescription = "${channel.name} banner",
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, MoPanel.copy(alpha = 0.85f))))
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MyOutletImage(
                                modelKeyOrUrl = channel.avatarKey,
                                contentDescription = "${channel.name} avatar",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MoPanel2)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(channel.name, style = MaterialTheme.typography.titleMedium, color = MoText)
                                Text(
                                    "@${channel.handle} · $mediaCount published",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MoAccent
                                )
                                if (channel.description.isNotBlank()) {
                                    Text(
                                        channel.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MoMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (!isOwnChannel) {
                                FilledTonalButton(
                                    onClick = { viewModel.toggleFollow(channel.id) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (isFollowing) MoHeroGlow else MoAccent,
                                        contentColor = if (isFollowing) MoAccent else MoOnAccent
                                    ),
                                    modifier = Modifier.testTag("follow_button_${channel.handle}")
                                ) {
                                    Text(if (isFollowing) "Following" else "Follow")
                                }
                            }
                        }
                    }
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
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    MyOutletImage(
                        modelKeyOrUrl = channel.bannerKey,
                        contentDescription = "${channel.name} banner",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(MoBg.copy(alpha = 0.3f), MoBg)))
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close channel", tint = MoText)
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MyOutletImage(
                            modelKeyOrUrl = channel.avatarKey,
                            contentDescription = "${channel.name} avatar",
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(MoPanel2)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(channel.name, style = MaterialTheme.typography.headlineMedium, color = MoText)
                            Text(
                                "@${channel.handle} · $followersCount follower${if (followersCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MoAccent
                            )
                        }
                        if (!isOwnChannel) {
                            Button(
                                onClick = { viewModel.toggleFollow(channel.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFollowing) MoPanel2 else MoAccent,
                                    contentColor = if (isFollowing) MoText else MoOnAccent
                                )
                            ) {
                                Text(if (isFollowing) "Following" else "Follow")
                            }
                        }
                    }

                    if (channel.description.isNotBlank()) {
                        Text(channel.description, style = MaterialTheme.typography.bodyLarge, color = MoLeadText)
                    }
                    if (channel.websiteUrl.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MoAccent, modifier = Modifier.size(16.dp))
                            Text(channel.websiteUrl, style = MaterialTheme.typography.bodySmall, color = MoMuted)
                        }
                    }
                    HorizontalDivider(color = MoLine, modifier = Modifier.padding(top = 6.dp))
                    Text("Published media (${mediaList.size})", style = MaterialTheme.typography.titleLarge, color = MoText)
                }
            }

            if (mediaList.isEmpty()) {
                item {
                    EmptyPanel(
                        title = "No published media yet",
                        message = "This channel has no verified worldwide items matching your current rating filter.",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(mediaList, key = { it.id }) { item ->
                    MediaCard(
                        item = item,
                        channel = channel,
                        isLive = item.contentType == "livestream",
                        onPlayClick = { viewModel.openMedia(item.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}
