package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.CreatorChannel
import com.example.data.MediaItem
import com.example.data.Validation
import com.example.ui.theme.*

@DrawableRes
fun thumbnailDrawableFor(key: String): Int = when (key.lowercase()) {
    "audio" -> R.drawable.img_thumb_audio
    "live" -> R.drawable.img_thumb_live
    "hero" -> R.drawable.img_hero_banner
    else -> R.drawable.img_thumb_documentary
}

@Composable
fun MyOutletImage(
    modelKeyOrUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val isRemote = modelKeyOrUrl.startsWith("https://")
    val fallbackRes = if (isRemote) R.drawable.img_thumb_documentary else thumbnailDrawableFor(modelKeyOrUrl)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

    AsyncImage(
        model = if (isRemote) modelKeyOrUrl else fallbackRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun BrandWordmark(modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(
            text = "My",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MoText
        )
        Text(
            text = "Outlet",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = MoAccent
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color = MoPanel2,
    contentColor: Color = MoAccent,
    showDot: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(contentColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MediaCard(
    item: MediaItem,
    channel: CreatorChannel?,
    isLive: Boolean = false,
    progressFraction: Float? = null,
    onPlayClick: () -> Unit,
    onChannelClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MoPanel,
        border = BorderStroke(1.dp, MoLine),
        modifier = modifier
            .fillMaxWidth()
            .testTag("media_card_${item.id}")
            .clickable(onClick = onPlayClick)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MoPanel2)
            ) {
                MyOutletImage(
                    modelKeyOrUrl = item.thumbnailKey,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.65f to Color.Transparent,
                                1f to MoBg.copy(alpha = 0.72f)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLive) {
                        StatusPill("LIVE", containerColor = MoLiveRed.copy(alpha = 0.92f), contentColor = Color.White, showDot = true)
                    } else {
                        val icon = if (item.contentType == "audio") Icons.Filled.Audiotrack else Icons.Filled.PlayArrow
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MoBg.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MoLine)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(icon, contentDescription = null, tint = MoAccent, modifier = Modifier.size(12.dp))
                                Text(
                                    text = item.contentType.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MoText
                                )
                            }
                        }
                    }
                    StatusPill(
                        label = item.contentRating,
                        containerColor = MoBg.copy(alpha = 0.78f),
                        contentColor = MoText
                    )
                }

                if (!isLive && item.durationSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MoBg.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = Validation.formatDuration(item.durationSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = MoText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                if (progressFraction != null && progressFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { progressFraction.coerceIn(0f, 1f) },
                        color = MoAccent,
                        trackColor = MoLine,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MoText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (channel != null) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MoAccent,
                            modifier = if (onChannelClick != null) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onChannelClick(channel.handle) }
                            } else Modifier
                        )
                        Text("·", color = MoMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MoMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (item.rightsVerified) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Verified worldwide rights",
                            tint = MoAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MoLeadText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MoText
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoMuted
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun EmptyPanel(
    title: String,
    message: String,
    icon: @Composable (() -> Unit) = {
        Icon(Icons.Filled.Sensors, contentDescription = null, tint = MoMuted, modifier = Modifier.size(32.dp))
    },
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MoPanel.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MoLine),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MoText)
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = MoMuted)
        }
    }
}

@Composable
fun StudioCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MoPanel,
        border = BorderStroke(1.dp, MoLine),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = MoText)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MoMuted)
                }
            }
            content()
        }
    }
}
