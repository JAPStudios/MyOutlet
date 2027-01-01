package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.CreatorChannel
import com.example.data.MediaItem
import com.example.data.Validation
import com.example.ui.theme.*
import kotlin.math.abs

private val avatarPalette = listOf(
    Color(0xFF1F6E8C), Color(0xFF7B3F61), Color(0xFF2E7D5B),
    Color(0xFF9A5B25), Color(0xFF4B4E8D), Color(0xFF8C3B3B),
    Color(0xFF2A6F6B), Color(0xFF5D6D2D)
)

private val thumbTintOverlays = listOf(
    Color(0x2200B8D4), Color(0x26D81B60), Color(0x22FFAB00),
    Color(0x2243A047), Color(0x267C4DFF), Color(0x22EF5350)
)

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

/**
 * Distinct circular creator avatar badge (clean initials on rich YouTube-like color ring).
 */
@Composable
fun CreatorAvatar(
    name: String,
    seed: String = name,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val color = avatarPalette[abs(seed.hashCode()) % avatarPalette.size]
    val initials = name
        .split(" ", "_", "&")
        .filter { it.isNotBlank() && it.first().isLetterOrDigit() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "M" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontSize = (size.value * 0.36f).sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Sleek YouTube-proportioned chip (32dp visual height) wrapped in a 48dp minimum touch target box
 * so Compose does NOT stretch the visible chip into a chunky 48dp block.
 */
@Composable
fun YouTubeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (selected) MoChipActive else MoPanel2,
            modifier = Modifier.height(32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                leadingIcon?.invoke()
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = if (selected) MoChipOnActive else MoText,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Authentic YouTube-style brand lockup: red rounded play badge + bold tight MyOutlet wordmark.
 */
@Composable
fun BrandWordmark(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = MoLiveRed,
            modifier = Modifier.size(width = 28.dp, height = 20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Text(
            text = "MyOutlet",
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            letterSpacing = (-0.8).sp,
            color = MoText
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color = MoPanel2,
    contentColor: Color = MoText,
    showDot: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(contentColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Pixel-accurate YouTube mobile video feed item:
 * Edge-to-edge 16:9 thumbnail + subtle mood tint + bottom-right duration or red LIVE badge +
 * compact 36dp circular avatar + bold 2-line title + single muted metadata line + 3-dot menu.
 */
@Composable
fun YouTubeVideoItem(
    item: MediaItem,
    channel: CreatorChannel?,
    viewCount: Int = 0,
    isLive: Boolean = false,
    progressFraction: Float? = null,
    onPlayClick: () -> Unit,
    onChannelClick: ((String) -> Unit)? = null,
    onSaveWatchlist: (() -> Unit)? = null,
    isSaved: Boolean = false,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val tintOverlay = thumbTintOverlays[abs(item.id.hashCode()) % thumbTintOverlays.size]

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MoBg)
            .testTag("media_card_${item.id}")
            .clickable(onClick = onPlayClick)
    ) {
        // Full-bleed 16:9 thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MoPanel)
        ) {
            MyOutletImage(
                modelKeyOrUrl = item.thumbnailKey,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle per-video tint + vignette so reused local assets feel visually distinct
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to tintOverlay,
                            0.6f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.42f)
                        )
                    )
            )

            // Bottom-right duration / LIVE badge
            if (isLive) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MoLiveRed,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.contentType == "audio") {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Black.copy(alpha = 0.82f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Headphones,
                                contentDescription = "Audio",
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(horizontal = 5.dp, vertical = 3.dp)
                                    .size(12.dp)
                            )
                        }
                    }
                    if (item.durationSeconds > 0) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Black.copy(alpha = 0.82f)
                        ) {
                            Text(
                                text = Validation.formatDuration(item.durationSeconds),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (progressFraction != null && progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    color = MoLiveRed,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }

        // Metadata row flush like YouTube mobile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 2.dp, top = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .width(42.dp)
                    .heightIn(min = 48.dp)
                    .clickable(enabled = channel != null && onChannelClick != null) {
                        if (channel != null) onChannelClick?.invoke(channel.handle)
                    }
            ) {
                CreatorAvatar(
                    name = channel?.name ?: item.title,
                    seed = channel?.id ?: item.id,
                    size = 36.dp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    ),
                    color = MoText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val metaParts = buildList {
                    if (channel != null) add(channel.name)
                    if (viewCount > 0) add("$viewCount views")
                    add(item.contentRating)
                    add(Validation.formatRelativeTime(item.publishedAt ?: item.submittedAt))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MoMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.rightsVerified) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Verified worldwide rights",
                            tint = MoMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("more_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options",
                        tint = MoText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MoPanel
                ) {
                    if (onSaveWatchlist != null) {
                        DropdownMenuItem(
                            text = { Text(if (isSaved) "Remove from Watch later" else "Save to Watch later", color = MoText) },
                            leadingIcon = {
                                Icon(
                                    if (isSaved) Icons.Filled.BookmarkRemove else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MoText
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onSaveWatchlist()
                            }
                        )
                    }
                    if (channel != null && onChannelClick != null) {
                        DropdownMenuItem(
                            text = { Text("Go to channel", color = MoText) },
                            leadingIcon = {
                                Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MoText)
                            },
                            onClick = {
                                menuExpanded = false
                                onChannelClick(channel.handle)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Play", color = MoText) },
                        leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = MoText) },
                        onClick = {
                            menuExpanded = false
                            onPlayClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CompactVideoRow(
    item: MediaItem,
    channel: CreatorChannel?,
    viewCount: Int = 0,
    isLive: Boolean = false,
    progressFraction: Float? = null,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tintOverlay = thumbTintOverlays[abs(item.id.hashCode()) % thumbTintOverlays.size]
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .width(152.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MoPanel)
        ) {
            MyOutletImage(
                modelKeyOrUrl = item.thumbnailKey,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(modifier = Modifier.fillMaxSize().background(tintOverlay))
            if (isLive) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = MoLiveRed,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        "LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            } else if (item.durationSeconds > 0) {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = Color.Black.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Text(
                        Validation.formatDuration(item.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
            if (progressFraction != null && progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    color = MoLiveRed,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .align(Alignment.BottomCenter)
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
                color = MoText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (channel != null) {
                Text(channel.name, style = MaterialTheme.typography.bodySmall, color = MoMuted, maxLines = 1)
            }
            val meta = if (viewCount > 0) "$viewCount views · ${item.contentRating}" else item.contentRating
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MoMuted, maxLines = 1)
        }

        if (trailing != null) {
            trailing()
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
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MoText
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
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
        shape = RoundedCornerShape(12.dp),
        color = MoPanel,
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
        shape = RoundedCornerShape(12.dp),
        color = MoPanel,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MoText)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MoMuted)
                }
            }
            content()
        }
    }
}
