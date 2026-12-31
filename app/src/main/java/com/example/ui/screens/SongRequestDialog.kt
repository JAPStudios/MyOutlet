package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NoiseGroundTrack
import com.example.data.Validation
import com.example.ui.MyOutletUiState
import com.example.ui.MyOutletViewModel
import com.example.ui.components.StudioCard
import com.example.ui.theme.*

@Composable
fun SongRequestDialog(
    streamId: String,
    ui: MyOutletUiState,
    viewModel: MyOutletViewModel,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val stream = ui.db.liveStreams.firstOrNull { it.id == streamId }
    if (stream == null) {
        onDismiss()
        return
    }

    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<List<NoiseGroundTrack>>(emptyList()) }
    var paymentMethod by remember { mutableStateOf("") }
    var paymentReference by remember { mutableStateOf("") }

    val filteredTracks = remember(ui.db.noiseGroundTracks, search) {
        val term = search.trim().lowercase()
        ui.db.noiseGroundTracks.filter {
            term.isEmpty() ||
                it.title.lowercase().contains(term) ||
                it.artistName.lowercase().contains(term) ||
                it.category.lowercase().contains(term)
        }
    }

    val totalMinor = stream.songRequestPriceMinor * selected.size

    Surface(
        color = MoBg.copy(alpha = 0.98f),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close song requests", tint = MoText)
                }
                Text("Request songs · SilentGround", style = MaterialTheme.typography.titleLarge, color = MoText, modifier = Modifier.weight(1f))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (stream.songRequestPaymentInstructions.isNotBlank()) {
                    item {
                        StudioCard(title = "Creator payment instructions") {
                            Text(stream.songRequestPaymentInstructions, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
                            Text(
                                "MyOutlet records the payment reference and creator decision; it does not collect, route or hold viewer payments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MoMuted
                            )
                        }
                    }
                }

                item {
                    StudioCard(title = "Search SilentGround") {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search song titles or artists", color = MoMuted) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MoMuted) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MoAccent,
                                unfocusedBorderColor = MoLine,
                                focusedContainerColor = MoInputBg,
                                unfocusedContainerColor = MoInputBg,
                                focusedTextColor = MoText,
                                unfocusedTextColor = MoText
                            )
                        )
                        filteredTracks.forEach { track ->
                            val already = selected.any { it.trackId == track.trackId }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MoInputBg,
                                border = BorderStroke(1.dp, MoLine),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.titleMedium, color = MoText)
                                        Text("${track.artistName} · ${track.category}", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                                    }
                                    FilledTonalButton(
                                        onClick = { if (!already && selected.size < 5) selected = selected + track },
                                        enabled = !already && selected.size < 5,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = if (already) MoHeroGlow else MoAccent,
                                            contentColor = if (already) MoAccent else MoOnAccent
                                        )
                                    ) {
                                        Text(if (already) "Selected" else "Add")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    StudioCard(
                        title = "Selected songs (${selected.size}/5)",
                        subtitle = "Songs enter the live queue in this order after the creator confirms receipt."
                    ) {
                        if (selected.isEmpty()) {
                            Text("No songs selected yet.", style = MaterialTheme.typography.bodySmall, color = MoMuted)
                        } else {
                            selected.forEachIndexed { idx, track ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MoInputBg,
                                    border = BorderStroke(1.dp, MoLine),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${idx + 1}. ${track.title} — ${track.artistName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MoText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (idx > 0) {
                                                    val list = selected.toMutableList()
                                                    list[idx] = list[idx - 1].also { list[idx - 1] = list[idx] }
                                                    selected = list
                                                }
                                            },
                                            enabled = idx > 0
                                        ) {
                                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = MoMuted)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (idx < selected.lastIndex) {
                                                    val list = selected.toMutableList()
                                                    list[idx] = list[idx + 1].also { list[idx + 1] = list[idx] }
                                                    selected = list
                                                }
                                            },
                                            enabled = idx < selected.lastIndex
                                        ) {
                                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = MoMuted)
                                        }
                                        IconButton(onClick = { selected = selected.filterNot { it.trackId == track.trackId } }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove song", tint = MoDanger)
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Total: ${Validation.formatMinorAmount(totalMinor, stream.songRequestCurrency)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MoAccent
                        )
                    }
                }

                item {
                    StudioCard(title = "Submit payment reference") {
                        OutlinedTextField(
                            value = paymentMethod,
                            onValueChange = { paymentMethod = it },
                            label = { Text("Payment method accepted by creator") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = paymentReference,
                            onValueChange = { paymentReference = it },
                            label = { Text("Transaction ID / payment reference") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                viewModel.submitSongRequestBatch(
                                    streamId = stream.id,
                                    tracks = selected,
                                    method = paymentMethod,
                                    reference = paymentReference,
                                    onSuccess = onDismiss
                                )
                            },
                            enabled = selected.isNotEmpty() && paymentMethod.isNotBlank() && paymentReference.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MoAccent, contentColor = MoOnAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("submit_song_request_button")
                        ) {
                            Text("Submit payment reference")
                        }
                    }
                }
            }
        }
    }
}
