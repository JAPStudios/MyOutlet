package com.example.data

import kotlinx.serialization.Serializable

@Serializable
enum class SessionRole(val label: String, val memberId: String?, val displayName: String) {
    VISITOR("Guest viewer", null, "Guest"),
    MEMBER("Member", "member_viewer_01", "Alex Rivera"),
    CREATOR("Creator", "member_creator_01", "Studio North"),
    SITE_OWNER("Site owner", "member_owner_01", "MyOutlet Admin");

    val isSignedIn: Boolean get() = memberId != null
    val isSiteOwner: Boolean get() = this == SITE_OWNER
    val canManageStudio: Boolean get() = this == CREATOR || this == SITE_OWNER
}

object ContentRatings {
    val ordered = listOf("TV-Y", "TV-Y7", "TV-G", "TV-PG", "TV-14", "TV-MA")
    val allWithUnrated = ordered + "Unrated"
    val filterOptions = listOf("all") + allWithUnrated
}

object ReportReasons {
    val content = listOf(
        "copyright", "harassment", "hate", "sexual_content",
        "violence", "self_harm", "misinformation", "spam", "other"
    )
    val liveChat = listOf(
        "harassment", "hate", "sexual_content", "violence",
        "self_harm", "spam", "threats", "other"
    )
}

object RightsBases {
    val all = listOf(
        "original_work" to "Original work",
        "licensed" to "Licensed",
        "public_domain" to "Public domain",
        "commissioned" to "Commissioned",
        "other" to "Other"
    )
}

@Serializable
data class MediaItem(
    val id: String,
    val title: String,
    val description: String = "",
    val mediaUrl: String,
    val mediaUploadSessionId: String = "",
    val thumbnailKey: String = "documentary", // "documentary", "audio", "live", or HTTPS URL
    val contentType: String = "video", // "video", "livestream", "audio"
    val contentRating: String = "TV-G",
    val category: String = "Other",
    val tags: List<String> = emptyList(),
    val language: String = "en",
    val durationSeconds: Int = 0,
    val rightsVerified: Boolean = false,
    val rightsValidUntil: Long? = null,
    val rightsRecordId: String = "",
    val rightsTerritories: List<String> = emptyList(),
    val creatorChannelId: String,
    val creatorMemberId: String,
    val status: String = "pending_review", // "pending_review", "published", "rejected", "removed"
    val submittedAt: Long = System.currentTimeMillis(),
    val publishedAt: Long? = null,
    val moderationNote: String = ""
)

@Serializable
data class MediaUploadSession(
    val id: String,
    val ownerMemberId: String,
    val fileName: String,
    val mimeType: String = "video/mp4",
    val mediaType: String = "video",
    val status: String = "ready", // "creating", "uploading", "uploaded", "ready", "submitted", "failed"
    val fileUrl: String = "",
    val sizeInBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val uploadedAt: Long? = null,
    val readyAt: Long? = null,
    val mediaItemId: String = "",
    val failureMessage: String = ""
)

@Serializable
data class ViewerPreference(
    val memberId: String,
    val maxContentRating: String = "TV-MA",
    val hideUnrated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ContentReport(
    val id: String,
    val mediaItemId: String,
    val reporterMemberId: String,
    val reason: String,
    val details: String = "",
    val status: String = "open", // "open", "resolved", "dismissed"
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewedBy: String = "",
    val resolution: String = "",
    val moderationNote: String = ""
)

@Serializable
data class RightsRecord(
    val id: String,
    val mediaItemId: String,
    val creatorMemberId: String,
    val rightsBasis: String = "original_work",
    val rightsHolder: String,
    val sourceDetails: String,
    val territories: List<String> = listOf("WORLDWIDE"),
    val validFrom: Long = System.currentTimeMillis(),
    val validUntil: Long? = null,
    val evidenceUrl: String = "",
    val status: String = "pending_review", // "pending_review", "verified", "rejected", "revoked"
    val declaredAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewerMemberId: String = "",
    val reviewNote: String = "",
    val reviewHistory: List<String> = emptyList()
)

@Serializable
data class LiveStream(
    val id: String,
    val streamPath: String,
    val streamKeyHash: String,
    val creatorChannelId: String,
    val creatorMemberId: String,
    val mediaItemId: String,
    val status: String = "awaiting_moderation", // "awaiting_moderation", "ready", "live", "ended", "cancelled"
    val protocol: String = "RTMPS",
    val ingestUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val startedAt: Long? = null,
    val endedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val songRequestsEnabled: Boolean = false,
    val songRequestPriceMinor: Long = 0L,
    val songRequestCurrency: String = "USD",
    val songRequestPaymentInstructions: String = ""
)

@Serializable
data class LiveChatMessage(
    val id: String,
    val liveStreamId: String,
    val mediaItemId: String,
    val creatorChannelId: String,
    val senderMemberId: String,
    val senderName: String,
    val body: String,
    val status: String = "published", // "published", "removed"
    val createdAt: Long = System.currentTimeMillis(),
    val moderatedAt: Long? = null,
    val moderatedBy: String = "",
    val moderationNote: String = ""
)

@Serializable
data class LiveChatReport(
    val id: String,
    val liveStreamId: String,
    val chatMessageId: String,
    val creatorChannelId: String,
    val reporterMemberId: String,
    val reason: String,
    val details: String = "",
    val status: String = "open", // "open", "resolved", "dismissed"
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
    val reviewedBy: String = "",
    val resolution: String = "", // "remove_message", "no_action", "other"
    val reviewNote: String = ""
)

@Serializable
data class LiveChatBan(
    val id: String,
    val creatorChannelId: String,
    val bannedMemberId: String,
    val bannedDisplayName: String = "Member",
    val moderatorMemberId: String,
    val reason: String = "",
    val status: String = "active", // "active", "lifted", "expired"
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null,
    val liftedAt: Long? = null,
    val liftedBy: String = "",
    val liftReason: String = ""
)

@Serializable
data class CreatorChannel(
    val id: String,
    val name: String,
    val handle: String,
    val description: String = "",
    val memberId: String,
    val avatarKey: String = "audio",
    val bannerKey: String = "hero",
    val websiteUrl: String = "",
    val socialLinks: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class NoiseGroundTrack(
    val trackId: String,
    val title: String,
    val artistName: String,
    val description: String,
    val category: String
)

@Serializable
data class SongRequest(
    val id: String,
    val title: String,
    val artist: String,
    val creatorChannelId: String,
    val liveStreamId: String,
    val requesterMemberId: String,
    val sourceService: String = "SilentGround",
    val sourceTrackId: String,
    val paymentBatchId: String,
    val paymentAmountMinor: Long,
    val paymentCurrency: String = "USD",
    val status: String = "pending_payment", // "pending_payment", "queued", "played", "skipped", "cancelled"
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class SongRequestPayment(
    val id: String,
    val liveStreamId: String,
    val creatorChannelId: String,
    val requesterMemberId: String,
    val requesterName: String = "Viewer",
    val amountMinor: Long,
    val currency: String = "USD",
    val paymentMethod: String,
    val paymentReference: String,
    val requestIds: List<String>,
    val status: String = "pending_confirmation", // "pending_confirmation", "confirmed", "rejected", "cancelled"
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedByMemberId: String = "",
    val reviewedAt: Long? = null,
    val reviewNote: String = ""
)

@Serializable
data class WatchlistEntry(
    val memberId: String,
    val mediaItemId: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Serializable
data class NotificationItem(
    val id: String,
    val notificationKey: String,
    val recipientMemberId: String,
    val actorMemberId: String = "",
    val type: String, // "new_follower", "new_comment", "song_request", "new_live_stream"
    val mediaItemId: String = "",
    val creatorChannelId: String = "",
    val sourceId: String,
    val message: String,
    val readAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class MediaPlaylist(
    val id: String,
    val creatorChannelId: String,
    val creatorMemberId: String,
    val title: String,
    val description: String = "",
    val visibility: String = "public", // "public", "unlisted", "private"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class PlaylistItem(
    val playlistId: String,
    val mediaItemId: String,
    val itemKey: String,
    val position: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class MediaLike(
    val likeKey: String,
    val mediaItemId: String,
    val memberId: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class MediaComment(
    val id: String,
    val mediaItemId: String,
    val memberId: String,
    val authorName: String,
    val body: String,
    val status: String = "published", // "published", "pending_review", "removed"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val moderationNote: String = ""
)

@Serializable
data class MediaMetric(
    val mediaItemId: String,
    val creatorChannelId: String,
    val playbackStarts: Int = 0,
    val watchTimeSeconds: Int = 0,
    val completions: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class CreatorFollow(
    val memberId: String,
    val creatorChannelId: String,
    val followedAt: Long = System.currentTimeMillis()
)

@Serializable
data class PlaybackProgress(
    val memberId: String,
    val mediaItemId: String,
    val positionSeconds: Int,
    val durationSeconds: Int,
    val completed: Boolean,
    val lastPlayedAt: Long = System.currentTimeMillis(),
    val watchTimeSeconds: Int = 0
)

@Serializable
data class AppDatabaseState(
    val seedVersion: Int = 1,
    val activeRole: SessionRole = SessionRole.CREATOR,
    val mediaItems: List<MediaItem> = emptyList(),
    val uploadSessions: List<MediaUploadSession> = emptyList(),
    val viewerPreferences: List<ViewerPreference> = emptyList(),
    val contentReports: List<ContentReport> = emptyList(),
    val rightsRecords: List<RightsRecord> = emptyList(),
    val liveStreams: List<LiveStream> = emptyList(),
    val liveChatMessages: List<LiveChatMessage> = emptyList(),
    val liveChatReports: List<LiveChatReport> = emptyList(),
    val liveChatBans: List<LiveChatBan> = emptyList(),
    val creatorChannels: List<CreatorChannel> = emptyList(),
    val songRequests: List<SongRequest> = emptyList(),
    val songRequestPayments: List<SongRequestPayment> = emptyList(),
    val watchlist: List<WatchlistEntry> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val playlists: List<MediaPlaylist> = emptyList(),
    val playlistItems: List<PlaylistItem> = emptyList(),
    val mediaLikes: List<MediaLike> = emptyList(),
    val mediaComments: List<MediaComment> = emptyList(),
    val mediaMetrics: List<MediaMetric> = emptyList(),
    val creatorFollows: List<CreatorFollow> = emptyList(),
    val playbackProgress: List<PlaybackProgress> = emptyList(),
    val noiseGroundTracks: List<NoiseGroundTrack> = emptyList()
)
