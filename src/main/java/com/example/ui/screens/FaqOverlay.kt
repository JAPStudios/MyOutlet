package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.StudioCard
import com.example.ui.theme.*

private val myOutletFaqs = listOf(
    "What can creators publish?" to
        "Creator channels can submit video and audio. MP4 uploads can be selected via Android Photo Picker; creators can also submit an HTTPS media URL.",
    "How do content ratings work?" to
        "Creators assign a content classification when submitting media. Viewer preferences filter the catalogue, but these classifications are not independently verified age checks.",
    "How are distribution rights reviewed?" to
        "Creators submit a declaration identifying the rights basis, rights holder, details and validity period. Media is not published until the declaration has been reviewed and verified for worldwide distribution.",
    "How does live streaming work?" to
        "Creators request a live-stream session in Creator Studio. A session must be reviewed before it can go live. Streaming uses RTMPS ingest and HLS playback addresses.",
    "How do paid song requests work?" to
        "Creators set a per-song price and payment instructions for each live stream. Viewers select tracks from SilentGround, choose a payment method and submit a payment reference. The creator verifies receipt outside MyOutlet and confirms the batch before its songs enter the live queue. MyOutlet records the confirmation but does not collect or hold the payment.",
    "Do viewers need an account?" to
        "Published media, live broadcasts and creator channels can be browsed publicly. A member account is required for following channels, saving media, commenting, playlists and joining live chat."
)

@Composable
fun FaqOverlay(onDismiss: () -> Unit) {
    BackHandler(onBack = onDismiss)

    Surface(
        color = MoBg,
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
                    Icon(Icons.Filled.Close, contentDescription = "Close FAQ", tint = MoText)
                }
                Text(
                    text = "Frequently asked questions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MoText
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(myOutletFaqs) { (q, a) ->
                    StudioCard(title = q) {
                        Text(a, style = MaterialTheme.typography.bodyMedium, color = MoLeadText)
                    }
                }
            }
        }
    }
}
