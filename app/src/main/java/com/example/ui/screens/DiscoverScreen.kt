package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ContentRatings
import com.example.data.Validation
import com.example.ui.AppTab
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    var showRatingMenu by remember { mutableStateOf(false) }
    var visibleLimit by remember { mutableIntStateOf(6) }

    val channelMap = remember(ui.db.creatorChannels) {
        ui.db.creatorChannels.associateBy { it.id }
    }

    val filteredMedia = remember(
        ui.db.mediaItems,
        ui.searchQuery,
        ui.selectedFormat,
        ui.selectedRatingFilter,
        ui.hideUnrated
    ) {
        val term = ui.searchQuery.trim().lowercase()
        ui.db.mediaItems
            .filter { it.status == "published" && it.contentType != "livestream" }
            .filter { Validation.isMediaRightsCurrent(it) }
            .filter { ui.selectedFormat == "all" || it.contentType == ui.selectedFormat }
            .filter { Validation.isRatingWithinFilter(it.contentRating, ui.selectedRatingFilter, ui.hideUnrated) }
            .filter { item ->
                if (term.isEmpty()) true
                else {
                    item.title.lowercase().contains(term) ||
                        item.description.lowercase().contains(term) ||
                        item.category.lowercase().contains(term) ||
                        item.tags.any { it.contains(term) }
                }
            }
            .sortedByDescending { it.publishedAt ?: it.submittedAt }
    }

    val displayedMedia = filteredMedia.take(visibleLimit)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 960.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }
        val rows = displayedMedia.chunked(columns)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 250.dp)
                        .background(MoBg)
                ) {
                    MyOutletImage(
                        modelKeyOrUrl = "hero",
                        contentDescription = "MyOutlet broadcast studio banner",
                        modifier = Modifier
                            .matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to MoBg.copy(alpha = 0.94f),
                                    0.65f to MoBg.copy(alpha = 0.78f),
                                    1f to MoHeroGlow.copy(alpha = 0.42f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tagline).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MoAccent
                        )
                        Text(
                            text = stringResource(R.string.hero_headline),
                            style = MaterialTheme.typography.displayLarge,
                            color = MoText
                        )
                        Text(
                            text = stringResource(R.string.hero_lead),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MoLeadText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { viewModel.selectTab(AppTab.CREATORS) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoAccent,
                                    contentColor = MoOnAccent
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("hero_explore_button")
                            ) {
                                Text(stringResource(R.string.action_explore))
                            }
                            OutlinedButton(
                                onClick = { viewModel.selectTab(AppTab.LIVE) },
                                border = BorderStroke(1.dp, MoLine),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MoPanel2.copy(alpha = 0.85f),
                                    contentColor = MoText
                                ),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("hero_live_button")
                            ) {
                                Icon(Icons.Filled.Sensors, contentDescription = null, tint = MoLiveRed, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_watch_live))
                            }
                        }
                    }
                }
            }

            // Section header + Search + Filters
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "Discover",
                        subtitle = "Published videos and audio with verified worldwide rights."
                    )

                    OutlinedTextField(
                        value = ui.searchQuery,
                        onValueChange = viewModel::updateSearch,
                        placeholder = { Text("Search titles, descriptions, categories or tags", color = MoMuted) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MoMuted) },
                        trailingIcon = {
                            if (ui.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearch("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = MoMuted)
                                }
                            }
                        },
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
                            .testTag("discover_search_input")
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val formats = listOf("all" to "All formats", "video" to "Video", "audio" to "Audio")
                        items(formats) { (value, label) ->
                            val selected = ui.selectedFormat == value
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.updateFormat(value) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MoPanel,
                                    labelColor = MoMuted,
                                    selectedContainerColor = MoAccent,
                                    selectedLabelColor = MoOnAccent
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MoLine,
                                    selectedBorderColor = MoAccent
                                ),
                                modifier = Modifier.testTag("format_chip_$value")
                            )
                        }

                        item {
                            Box {
                                FilterChip(
                                    selected = ui.selectedRatingFilter != "all",
                                    onClick = { showRatingMenu = true },
                                    label = {
                                        Text(
                                            if (ui.selectedRatingFilter == "all") "All ratings"
                                            else "Max: ${ui.selectedRatingFilter}"
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MoPanel,
                                        labelColor = MoText,
                                        selectedContainerColor = MoHeroGlow,
                                        selectedLabelColor = MoAccent
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = ui.selectedRatingFilter != "all",
                                        borderColor = MoLine,
                                        selectedBorderColor = MoAccent
                                    ),
                                    modifier = Modifier.testTag("rating_filter_chip")
                                )
                                DropdownMenu(
                                    expanded = showRatingMenu,
                                    onDismissRequest = { showRatingMenu = false },
                                    containerColor = MoPanel
                                ) {
                                    ContentRatings.filterOptions.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (option == "all") "All ratings" else option,
                                                    color = if (option == ui.selectedRatingFilter) MoAccent else MoText
                                                )
                                            },
                                            onClick = {
                                                showRatingMenu = false
                                                viewModel.updateRatingFilter(option)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            FilterChip(
                                selected = ui.hideUnrated,
                                onClick = { viewModel.updateHideUnrated(!ui.hideUnrated) },
                                label = { Text("Hide unrated") },
                                leadingIcon = if (ui.hideUnrated) {
                                    { Icon(Icons.Filled.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MoPanel,
                                    labelColor = MoMuted,
                                    selectedContainerColor = MoHeroGlow,
                                    selectedLabelColor = MoAccent
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = ui.hideUnrated,
                                    borderColor = MoLine,
                                    selectedBorderColor = MoAccent
                                ),
                                modifier = Modifier.testTag("hide_unrated_chip")
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.rating_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MoMuted
                    )

                    Text(
                        text = "${filteredMedia.size} published item${if (filteredMedia.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MoMuted
                    )
                }
            }

            if (filteredMedia.isEmpty()) {
                item {
                    EmptyPanel(
                        title = "No matching media",
                        message = "Try clearing your search term, format filter, or content-rating preference.",
                        icon = { Icon(Icons.Filled.SearchOff, contentDescription = null, tint = MoMuted, modifier = Modifier.size(32.dp)) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                items(rows) { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { item ->
                            MediaCard(
                                item = item,
                                channel = channelMap[item.creatorChannelId],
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

                if (visibleLimit < filteredMedia.size) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = { visibleLimit += 6 },
                                border = BorderStroke(1.dp, MoLine),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoText),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.testTag("load_more_button")
                            ) {
                                Text("Load more")
                            }
                        }
                    }
                }
            }

            // Footer
            item {
                HorizontalDivider(
                    color = MoLine,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp)
                )
                Text(
                    text = stringResource(R.string.footer_copy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MoMuted,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
