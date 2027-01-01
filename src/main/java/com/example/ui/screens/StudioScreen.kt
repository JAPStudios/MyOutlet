package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.EmptyPanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioCard
import com.example.ui.theme.*
import java.util.Locale

private enum class StudioSection(val label: String) {
    MEDIA("Channel & Media"),
    RIGHTS("Rights & Analytics"),
    LIVE("Live & Queue"),
    MODERATION("Moderation")
}

@Composable
fun StudioScreen(
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    modifier: Modifier = Modifier
) {
    val role = ui.db.activeRole
    val memberId = role.memberId

    if (memberId == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyPanel(
                title = "Creator studio",
                message = "Sign in as a Creator or Site owner to manage your channel profile, upload media, declare distribution rights, run live streams, and review moderation queues.",
                icon = { Icon(Icons.Filled.VideoSettings, contentDescription = null, tint = MoAccent, modifier = Modifier.size(36.dp)) }
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { viewModel.switchRole(SessionRole.CREATOR) },
                    colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)
                ) { Text("Sign in as Creator") }
                OutlinedButton(
                    onClick = { viewModel.switchRole(SessionRole.SITE_OWNER) },
                    border = BorderStroke(1.dp, MoLine)
                ) { Text("Site owner", color = MoText) }
            }
        }
        return
    }

    val sections = remember(role) {
        if (role.isSiteOwner) StudioSection.entries
        else StudioSection.entries.filter { it != StudioSection.MODERATION }
    }
    var activeSection by remember(role) { mutableStateOf(sections.first()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Creator studio",
                subtitle = "Signed in as ${role.label} (${role.displayName})"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections) { section ->
                    val selected = activeSection == section
                    FilterChip(
                        selected = selected,
                        onClick = { activeSection = section },
                        label = { Text(section.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MoPanel,
                            labelColor = MoMuted,
                            selectedContainerColor = MoAccent,
                            selectedLabelColor = MoOnAccent
                        ),
                        modifier = Modifier.testTag("studio_tab_${section.name.lowercase()}")
                    )
                }
            }
        }

        when (activeSection) {
            StudioSection.MEDIA -> {
                item { ChannelProfileCard(ui, viewModel) }
                item { SubmitMediaCard(ui, viewModel) }
                item { MySubmissionsCard(ui) }
            }
            StudioSection.RIGHTS -> {
                item { RightsDeclarationCard(ui, viewModel) }
                item { CreatorAnalyticsCard(ui) }
                item { ChannelPendingCommentsCard(ui, viewModel) }
            }
            StudioSection.LIVE -> {
                item { LiveBroadcastStudioCard(ui, viewModel) }
                item { SongQueueManagementCard(ui, viewModel) }
                item { ChatBansCard(ui, viewModel) }
            }
            StudioSection.MODERATION -> {
                item { SiteModerationPanel(ui, viewModel) }
            }
        }
    }
}

@Composable
private fun ChannelProfileCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val memberId = ui.db.activeRole.memberId ?: return
    val existing = ui.db.creatorChannels.firstOrNull { it.memberId == memberId }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var handle by remember(existing?.id) { mutableStateOf(existing?.handle ?: "") }
    var desc by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }
    var website by remember(existing?.id) { mutableStateOf(existing?.websiteUrl ?: "") }
    var socials by remember(existing?.id) { mutableStateOf(existing?.socialLinks?.joinToString("\n") ?: "") }

    StudioCard(title = "Channel profile", subtitle = "Handles accept lowercase letters, numbers, and underscores.") {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Channel handle") }, placeholder = { Text("channel_handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website HTTPS URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = socials, onValueChange = { socials = it }, label = { Text("Social links (one HTTPS URL per line)") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { viewModel.saveChannel(name, handle, desc, website, socials) },
            colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
            modifier = Modifier.testTag("save_channel_button")
        ) { Text("Save channel") }
    }
}

@Composable
private fun SubmitMediaCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("video") }
    var rating by remember { mutableStateOf("TV-PG") }
    var category by remember { mutableStateOf("Other") }
    var tags by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("en") }
    var duration by remember { mutableStateOf("0") }
    var mediaUrl by remember { mutableStateOf("") }
    var pickedUploadId by remember { mutableStateOf("") }
    var pickedLabel by remember { mutableStateOf("") }
    var showRatingMenu by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            var fileName = "picked_video.mp4"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
            viewModel.recordPickedVideo(fileName, size, uri.toString()) { session ->
                pickedUploadId = session.id
                pickedLabel = session.fileName
            }
        }
    }

    StudioCard(title = "Submit media", subtitle = "Media enters pending review until rights are verified.") {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("video" to "Video", "audio" to "Audio").forEach { (value, label) ->
                FilterChip(
                    selected = format == value,
                    onClick = { format = value },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoAccent, selectedLabelColor = MoOnAccent)
                )
            }
            Box {
                FilterChip(
                    selected = true,
                    onClick = { showRatingMenu = true },
                    label = { Text(rating) },
                    trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                DropdownMenu(expanded = showRatingMenu, onDismissRequest = { showRatingMenu = false }, containerColor = MoPanel) {
                    ContentRatings.allWithUnrated.forEach { opt ->
                        DropdownMenuItem(text = { Text(opt, color = MoText) }, onClick = { rating = opt; showRatingMenu = false })
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Lang") }, singleLine = true, modifier = Modifier.width(80.dp))
            OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Sec") }, singleLine = true, modifier = Modifier.width(80.dp))
        }
        OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = mediaUrl, onValueChange = { mediaUrl = it }, label = { Text("External HTTPS media URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        OutlinedButton(
            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
            border = BorderStroke(1.dp, MoLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.VideoFile, contentDescription = null, tint = MoAccent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (pickedLabel.isNotBlank()) "Ready: $pickedLabel" else "Select MP4 via Photo Picker", color = MoText)
        }

        Button(
            onClick = {
                viewModel.submitContent(
                    title = title, desc = desc, type = format, rating = rating,
                    category = category, tags = tags, language = language,
                    durationSeconds = duration.toIntOrNull() ?: 0,
                    mediaUrl = mediaUrl, uploadSessionId = pickedUploadId
                ) {
                    title = ""; desc = ""; tags = ""; mediaUrl = ""; pickedUploadId = ""; pickedLabel = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("submit_media_button")
        ) { Text("Submit for review") }
    }
}

@Composable
private fun MySubmissionsCard(ui: MyOutletUiState) {
    val memberId = ui.db.activeRole.memberId ?: return
    val items = ui.db.mediaItems.filter { it.creatorMemberId == memberId }.sortedByDescending { it.submittedAt }
    StudioCard(title = "My submissions (${items.size})") {
        if (items.isEmpty()) {
            Text("No submitted media yet.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
        } else {
            items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium, color = MoText)
                        Text(
                            "${item.contentType} · ${item.contentRating} · Rights: ${if (item.rightsVerified) "verified" else "pending"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MoMuted
                        )
                    }
                    StatusPill(
                        label = item.status.replace('_', ' '),
                        contentColor = when (item.status) {
                            "published" -> MoSuccess
                            "rejected", "removed" -> MoDanger
                            else -> MoWarning
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RightsDeclarationCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val memberId = ui.db.activeRole.memberId ?: return
    val myMedia = ui.db.mediaItems.filter { it.creatorMemberId == memberId }
    var selectedMediaId by remember(myMedia) { mutableStateOf(myMedia.firstOrNull()?.id ?: "") }
    var basis by remember { mutableStateOf("original_work") }
    var holder by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var evidenceUrl by remember { mutableStateOf("") }
    var showMediaMenu by remember { mutableStateOf(false) }

    StudioCard(
        title = "Distribution rights declaration",
        subtitle = "Verified worldwide distribution rights are required before publishing."
    ) {
        if (myMedia.isEmpty()) {
            Text("Submit a media item first to declare distribution rights.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
        } else {
            Box {
                OutlinedButton(onClick = { showMediaMenu = true }, border = BorderStroke(1.dp, MoLine), modifier = Modifier.fillMaxWidth()) {
                    Text(myMedia.firstOrNull { it.id == selectedMediaId }?.title ?: "Select media", color = MoText, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MoMuted)
                }
                DropdownMenu(expanded = showMediaMenu, onDismissRequest = { showMediaMenu = false }, containerColor = MoPanel) {
                    myMedia.forEach { m ->
                        DropdownMenuItem(text = { Text(m.title, color = MoText) }, onClick = { selectedMediaId = m.id; showMediaMenu = false })
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(RightsBases.all) { (key, label) ->
                    FilterChip(
                        selected = basis == key,
                        onClick = { basis = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MoAccent, selectedLabelColor = MoOnAccent)
                    )
                }
            }
            OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Rights holder") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Ownership or licence details") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = evidenceUrl, onValueChange = { evidenceUrl = it }, label = { Text("Evidence HTTPS URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    viewModel.submitRights(selectedMediaId, basis, holder, details, null, evidenceUrl) {
                        holder = ""; details = ""; evidenceUrl = ""
                    }
                },
                enabled = selectedMediaId.isNotBlank() && holder.isNotBlank() && details.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)
            ) { Text("Submit rights declaration") }
        }
        val myRecords = ui.db.rightsRecords.filter { it.creatorMemberId == memberId }
        if (myRecords.isNotEmpty()) {
            HorizontalDivider(color = MoLine)
            myRecords.forEach { rec ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ui.db.mediaItems.firstOrNull { it.id == rec.mediaItemId }?.title ?: rec.mediaItemId, style = MaterialTheme.typography.bodyMedium, color = MoText)
                        Text("${rec.rightsHolder} · ${rec.territories.joinToString()}", style = MaterialTheme.typography.labelSmall, color = MoMuted)
                    }
                    StatusPill(rec.status, contentColor = if (rec.status == "verified") MoSuccess else MoWarning)
                }
            }
        }
    }
}

@Composable
private fun CreatorAnalyticsCard(ui: MyOutletUiState) {
    val memberId = ui.db.activeRole.memberId ?: return
    val myChannelIds = ui.db.creatorChannels.filter { it.memberId == memberId }.map { it.id }.toSet()
    val metrics = ui.db.mediaMetrics.filter { it.creatorChannelId in myChannelIds }
    val starts = metrics.sumOf { it.playbackStarts }
    val watchSec = metrics.sumOf { it.watchTimeSeconds }
    val completions = metrics.sumOf { it.completions }
    val avgSec = if (starts > 0) watchSec / starts else 0

    StudioCard(
        title = "Creator analytics",
        subtitle = "Derived from client-reported playback progress; approximate, not audited."
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricTile("Starts", starts.toString(), Modifier.weight(1f))
            MetricTile("Watch time", "${watchSec / 60}m", Modifier.weight(1f))
            MetricTile("Avg", Validation.formatDuration(avgSec), Modifier.weight(1f))
            MetricTile("Done", completions.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(10.dp), color = MoInputBg, border = BorderStroke(1.dp, MoLine), modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = MoAccent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MoMuted)
        }
    }
}

@Composable
private fun ChannelPendingCommentsCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val memberId = ui.db.activeRole.memberId ?: return
    val myChannelIds = ui.db.creatorChannels.filter { it.memberId == memberId }.map { it.id }.toSet()
    val myMediaIds = ui.db.mediaItems.filter { it.creatorChannelId in myChannelIds }.map { it.id }.toSet()
    val pending = ui.db.mediaComments.filter { it.mediaItemId in myMediaIds && it.status == "pending_review" }

    StudioCard(title = "Comments awaiting review (${pending.size})") {
        if (pending.isEmpty()) {
            Text("No pending comments on your channel.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
        } else {
            pending.forEach { c ->
                Surface(shape = RoundedCornerShape(10.dp), color = MoInputBg, border = BorderStroke(1.dp, MoLine), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(c.authorName, style = MaterialTheme.typography.labelLarge, color = MoAccent)
                        Text(c.body, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.moderateComment(c.id, "published", "Approved by creator", true) }, colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)) { Text("Approve") }
                            OutlinedButton(onClick = { viewModel.moderateComment(c.id, "removed", "Removed by creator", true) }) { Text("Remove", color = MoDanger) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveBroadcastStudioCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val memberId = ui.db.activeRole.memberId ?: return
    val myStreams = ui.db.liveStreams.filter { it.creatorMemberId == memberId || ui.db.activeRole.isSiteOwner }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var songEnabled by remember { mutableStateOf(false) }
    var priceDollars by remember { mutableStateOf("2.00") }
    var currency by remember { mutableStateOf("USD") }
    var instructions by remember { mutableStateOf("") }
    var latestIngest by remember { mutableStateOf("") }

    StudioCard(title = "Live broadcast", subtitle = "Streams require owner review before going live.") {
        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Stream title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Enable song requests", style = MaterialTheme.typography.bodyMedium, color = MoText)
            Switch(checked = songEnabled, onCheckedChange = { songEnabled = it })
        }
        if (songEnabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = priceDollars, onValueChange = { priceDollars = it }, label = { Text("Price") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = currency, onValueChange = { currency = it.uppercase(Locale.ROOT).take(3) }, label = { Text("Currency") }, singleLine = true, modifier = Modifier.width(100.dp))
            }
            OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Payment instructions (reference only)") }, modifier = Modifier.fillMaxWidth())
        }
        Button(
            onClick = {
                val minor = ((priceDollars.toDoubleOrNull() ?: 1.0) * 100.0).toLong()
                viewModel.createLiveStream(title, desc, "TV-PG", "Live", songEnabled, minor, currency, instructions) { ls ->
                    latestIngest = ls.ingestUrl
                    title = ""; desc = ""; instructions = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)
        ) { Text("Create live stream") }

        if (latestIngest.isNotBlank()) {
            OutlinedTextField(value = latestIngest, onValueChange = {}, readOnly = true, label = { Text("RTMPS ingest address") }, modifier = Modifier.fillMaxWidth())
        }
        myStreams.forEach { ls ->
            val media = ui.db.mediaItems.firstOrNull { it.id == ls.mediaItemId }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(media?.title ?: ls.streamPath, style = MaterialTheme.typography.bodyMedium, color = MoText)
                    Text("${ls.protocol} · ${ls.status.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = MoMuted)
                }
                if (ls.status in listOf("live", "ready", "awaiting_moderation")) {
                    OutlinedButton(onClick = { viewModel.endLiveStream(ls.id) }) {
                        Text("End", color = MoDanger)
                    }
                }
            }
        }
    }
}

@Composable
private fun SongQueueManagementCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val pendingBatches = ui.db.songRequestPayments.filter { it.status == "pending_confirmation" }
    val queuedSongs = ui.db.songRequests.filter { it.status == "queued" }

    StudioCard(title = "Song queue & payment references", subtitle = "Verify payment externally before confirming a batch.") {
        Text("Pending payment confirmations (${pendingBatches.size})", style = MaterialTheme.typography.labelLarge, color = MoAccent)
        if (pendingBatches.isEmpty()) {
            Text("No unconfirmed payment batches.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
        } else {
            pendingBatches.forEach { b ->
                Surface(shape = RoundedCornerShape(10.dp), color = MoInputBg, border = BorderStroke(1.dp, MoLine), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${b.requesterName} · ${Validation.formatMinorAmount(b.amountMinor, b.currency)} (${b.requestIds.size} song${if (b.requestIds.size == 1) "" else "s"})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MoText
                        )
                        Text("Method: ${b.paymentMethod} · Ref: ${b.paymentReference}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.reviewSongPayment(b.id, true, "Confirmed") }, colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)) { Text("Confirm") }
                            OutlinedButton(onClick = { viewModel.reviewSongPayment(b.id, false, "Rejected") }) { Text("Reject", color = MoDanger) }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MoLine)
        Text("Queued songs (${queuedSongs.size})", style = MaterialTheme.typography.labelLarge, color = MoAccent)
        if (queuedSongs.isEmpty()) {
            Text("No confirmed songs in queue.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
        } else {
            queuedSongs.forEach { req ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(req.title, style = MaterialTheme.typography.bodyMedium, color = MoText)
                        Text("${req.artist} · ${req.sourceService}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                    }
                    TextButton(onClick = { viewModel.setSongRequestStatus(req.id, "played") }) { Text("Played", color = MoSuccess) }
                    TextButton(onClick = { viewModel.setSongRequestStatus(req.id, "skipped") }) { Text("Skip", color = MoMuted) }
                }
            }
        }
    }
}

@Composable
private fun ChatBansCard(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val activeBans = ui.db.liveChatBans.filter { it.status == "active" }
    StudioCard(title = "Live-chat restrictions (${activeBans.size})") {
        if (activeBans.isEmpty()) {
            Text("No active timeouts or bans.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
        } else {
            activeBans.forEach { ban ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ban.bannedDisplayName, style = MaterialTheme.typography.bodyMedium, color = MoText)
                        Text(ban.reason.ifBlank { "Restricted" }, style = MaterialTheme.typography.bodySmall, color = MoMuted)
                    }
                    TextButton(onClick = { viewModel.liftChatBan(ban.id) }) { Text("Lift", color = MoAccent) }
                }
            }
        }
    }
}

@Composable
private fun SiteModerationPanel(ui: MyOutletUiState, viewModel: MyOutletViewModel) {
    val pendingRights = ui.db.rightsRecords.filter { it.status == "pending_review" }
    val pendingMedia = ui.db.mediaItems.filter { it.status == "pending_review" }
    val openContentReports = ui.db.contentReports.filter { it.status == "open" }
    val openChatReports = ui.db.liveChatReports.filter { it.status == "open" }
    val pendingComments = ui.db.mediaComments.filter { it.status == "pending_review" }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StudioCard(title = "Rights declarations (${pendingRights.size})") {
            if (pendingRights.isEmpty()) Text("No pending rights declarations.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            pendingRights.forEach { rr ->
                val mediaTitle = ui.db.mediaItems.firstOrNull { it.id == rr.mediaItemId }?.title ?: rr.mediaItemId
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$mediaTitle — ${rr.rightsHolder}", style = MaterialTheme.typography.bodyMedium, color = MoText)
                    Text("${rr.rightsBasis} · ${rr.sourceDetails}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.reviewRights(rr.id, "verified", "Verified worldwide rights.") }, colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)) { Text("Verify") }
                        OutlinedButton(onClick = { viewModel.reviewRights(rr.id, "rejected", "Insufficient rights evidence.") }) { Text("Reject", color = MoDanger) }
                    }
                }
            }
        }

        StudioCard(title = "Media submissions (${pendingMedia.size})") {
            if (pendingMedia.isEmpty()) Text("No pending submissions.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            pendingMedia.forEach { m ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(m.title, style = MaterialTheme.typography.bodyMedium, color = MoText)
                    Text("${m.contentType} · ${m.contentRating} · Rights: ${if (m.rightsVerified) "verified" else "unverified"}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.moderateContent(m.id, "published", "Approved") }, colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)) { Text("Publish") }
                        OutlinedButton(onClick = { viewModel.moderateContent(m.id, "rejected", "Needs changes") }) { Text("Reject", color = MoDanger) }
                    }
                }
            }
        }

        StudioCard(title = "Open content reports (${openContentReports.size})") {
            if (openContentReports.isEmpty()) Text("No open content reports.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            openContentReports.forEach { r ->
                val title = ui.db.mediaItems.firstOrNull { it.id == r.mediaItemId }?.title ?: r.mediaItemId
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("$title — ${r.reason}", style = MaterialTheme.typography.bodyMedium, color = MoText)
                    if (r.details.isNotBlank()) Text(r.details, style = MaterialTheme.typography.bodySmall, color = MoMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.resolveContentReport(r.id, "remove_media", "Removed") }, colors = ButtonDefaults.buttonColors(containerColor = MoDanger, contentColor = MoBg)) { Text("Remove media") }
                        OutlinedButton(onClick = { viewModel.resolveContentReport(r.id, "dismissed", "No violation") }) { Text("Dismiss", color = MoText) }
                    }
                }
            }
        }

        StudioCard(title = "Open live-chat reports (${openChatReports.size})") {
            if (openChatReports.isEmpty()) Text("No open live-chat reports.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            openChatReports.forEach { r ->
                val body = ui.db.liveChatMessages.firstOrNull { it.id == r.chatMessageId }?.body ?: "(message)"
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${r.reason}: \"$body\"", style = MaterialTheme.typography.bodyMedium, color = MoText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.resolveChatReport(r.id, "remove_message", "Removed") }, colors = ButtonDefaults.buttonColors(containerColor = MoDanger, contentColor = MoBg)) { Text("Remove msg") }
                        OutlinedButton(onClick = { viewModel.resolveChatReport(r.id, "no_action", "Dismissed") }) { Text("No action", color = MoText) }
                    }
                }
            }
        }

        StudioCard(title = "Pending comments (${pendingComments.size})") {
            if (pendingComments.isEmpty()) Text("No pending comments.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
            pendingComments.forEach { c ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${c.authorName}: ${c.body}", style = MaterialTheme.typography.bodyMedium, color = MoText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.moderateComment(c.id, "published", "Approved", false) }, colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent)) { Text("Approve") }
                        OutlinedButton(onClick = { viewModel.moderateComment(c.id, "removed", "Removed", false) }) { Text("Remove", color = MoDanger) }
                    }
                }
            }
        }
    }
}
