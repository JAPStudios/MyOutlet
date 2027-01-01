package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.util.UUID

class MyOutletRepository(context: Context) {
    private val storeFile = File(context.applicationContext.filesDir, "myoutlet_store.json")
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false; encodeDefaults = true }

    private val _state = MutableStateFlow(SeedData.initial())
    val state: StateFlow<AppDatabaseState> = _state.asStateFlow()

    suspend fun load() = withContext(Dispatchers.IO) {
        if (storeFile.exists()) {
            try {
                val decoded = json.decodeFromString<AppDatabaseState>(storeFile.readText())
                if (decoded.seedVersion >= SeedData.CURRENT_VERSION) {
                    _state.value = decoded
                    return@withContext
                }
            } catch (_: Exception) {
                // Fall through to seed data if file was corrupted
            }
        }
        val initial = SeedData.initial()
        _state.value = initial
        persist(initial)
    }

    private suspend fun updateState(transform: (AppDatabaseState) -> AppDatabaseState) {
        val next = transform(_state.value)
        _state.value = next
        withContext(Dispatchers.IO) {
            persist(next)
        }
    }

    private fun persist(snapshot: AppDatabaseState) {
        val tmp = File(storeFile.parentFile, "myoutlet_store.tmp")
        tmp.writeText(json.encodeToString(AppDatabaseState.serializer(), snapshot))
        if (!tmp.renameTo(storeFile)) {
            storeFile.writeText(json.encodeToString(AppDatabaseState.serializer(), snapshot))
            tmp.delete()
        }
    }

    private fun newId(prefix: String) = "${prefix}_${UUID.randomUUID().toString().take(8)}"

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun requireMemberId(snapshot: AppDatabaseState = _state.value): String =
        snapshot.activeRole.memberId ?: throw IllegalStateException("A signed-in site member is required.")

    private fun requireSiteOwner(snapshot: AppDatabaseState = _state.value): String {
        if (!snapshot.activeRole.isSiteOwner) {
            throw IllegalStateException("Site owner privileges are required.")
        }
        return requireMemberId(snapshot)
    }

    fun getCurrentPreference(snapshot: AppDatabaseState = _state.value): ViewerPreference {
        val memberId = snapshot.activeRole.memberId ?: return ViewerPreference("guest", "TV-MA", false)
        return snapshot.viewerPreferences.firstOrNull { it.memberId == memberId }
            ?: ViewerPreference(memberId, "TV-MA", false)
    }

    fun getMyChannel(snapshot: AppDatabaseState = _state.value): CreatorChannel? {
        val memberId = snapshot.activeRole.memberId ?: return null
        return snapshot.creatorChannels.firstOrNull { it.memberId == memberId }
    }

    suspend fun switchRole(role: SessionRole) {
        updateState { it.copy(activeRole = role) }
    }

    suspend fun saveViewingPreferences(maxContentRating: String, hideUnrated: Boolean) {
        val memberId = requireMemberId()
        require(maxContentRating in ContentRatings.ordered) {
            "Maximum content rating must be TV-Y, TV-Y7, TV-G, TV-PG, TV-14 or TV-MA."
        }
        updateState { s ->
            val updated = ViewerPreference(memberId, maxContentRating, hideUnrated, System.currentTimeMillis())
            val others = s.viewerPreferences.filterNot { it.memberId == memberId }
            s.copy(viewerPreferences = others + updated)
        }
    }

    suspend fun saveMyChannel(
        name: String,
        handle: String,
        description: String,
        websiteUrl: String,
        socialLinksRaw: String
    ): CreatorChannel {
        val s = _state.value
        val ownerId = requireMemberId(s)
        val cleanName = Validation.requiredText(name, "Channel name", 80)
        val cleanHandle = Validation.validateHandle(handle)
        val cleanDesc = Validation.optionalText(description, "Description", 500)
        val cleanWebsite = Validation.optionalHttpsUrl(websiteUrl, "Website URL")
        val cleanSocials = socialLinksRaw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { Validation.validateHttpsUrl(it, "Social link") }
            .distinct()
            .take(10)

        val existing = s.creatorChannels.firstOrNull { it.memberId == ownerId }
        val collision = s.creatorChannels.firstOrNull { it.handle == cleanHandle && it.id != existing?.id }
        require(collision == null) { "That channel handle is already in use." }

        val now = System.currentTimeMillis()
        val saved = existing?.copy(
            name = cleanName,
            handle = cleanHandle,
            description = cleanDesc,
            websiteUrl = cleanWebsite,
            socialLinks = cleanSocials,
            updatedAt = now
        ) ?: CreatorChannel(
            id = newId("ch"),
            name = cleanName,
            handle = cleanHandle,
            description = cleanDesc,
            memberId = ownerId,
            avatarKey = "documentary",
            bannerKey = "hero",
            websiteUrl = cleanWebsite,
            socialLinks = cleanSocials,
            createdAt = now,
            updatedAt = now
        )

        updateState { state ->
            val list = state.creatorChannels.filterNot { it.id == saved.id } + saved
            state.copy(creatorChannels = list)
        }
        return saved
    }

    suspend fun createUploadSession(fileName: String, sizeInBytes: Long, fileUri: String): MediaUploadSession {
        val ownerId = requireMemberId()
        val cleanName = Validation.requiredText(fileName, "File name", 180)
        val cleanUri = fileUri.trim()
        require(cleanUri.isNotEmpty()) { "Selected video URI is missing." }
        val now = System.currentTimeMillis()
        val session = MediaUploadSession(
            id = newId("upl"),
            ownerMemberId = ownerId,
            fileName = cleanName,
            mimeType = "video/mp4",
            mediaType = "video",
            status = "ready",
            fileUrl = cleanUri,
            sizeInBytes = sizeInBytes.coerceAtLeast(1L),
            createdAt = now,
            uploadedAt = now,
            readyAt = now
        )
        updateState { it.copy(uploadSessions = listOf(session) + it.uploadSessions) }
        return session
    }

    suspend fun submitContent(
        title: String,
        description: String,
        contentType: String,
        contentRating: String,
        category: String,
        tagsRaw: String,
        language: String,
        durationSeconds: Int,
        mediaUrl: String,
        uploadSessionId: String
    ): MediaItem {
        val s = _state.value
        val ownerId = requireMemberId(s)
        val channel = getMyChannel(s)
            ?: throw IllegalStateException("Create a creator channel before submitting media.")
        val cleanTitle = Validation.requiredText(title, "Title", 120)
        val cleanDesc = Validation.optionalText(description, "Description", 2000)
        require(contentType in listOf("video", "audio")) { "Select video or audio format." }
        require(contentRating in ContentRatings.allWithUnrated) { "Unsupported content rating." }
        val cleanCategory = Validation.optionalText(category, "Category", 50).ifEmpty { "Other" }
        val cleanTags = Validation.normalizeTags(tagsRaw)
        val cleanLang = Validation.normalizeLanguage(language)
        require(durationSeconds in 0..86400) { "Duration must be between 0 and 86400 seconds." }

        val resolvedUrl = when {
            uploadSessionId.isNotBlank() -> {
                val session = s.uploadSessions.firstOrNull { it.id == uploadSessionId && it.ownerMemberId == ownerId }
                    ?: throw IllegalArgumentException("Upload session not found.")
                if (session.fileUrl.isBlank()) {
                    throw IllegalArgumentException("Upload session has no media URI.")
                }
                session.fileUrl
            }
            mediaUrl.isNotBlank() -> Validation.validateHttpsUrl(mediaUrl, "Media URL")
            else -> throw IllegalArgumentException("Provide an HTTPS media URL or select an MP4 upload.")
        }

        val now = System.currentTimeMillis()
        val item = MediaItem(
            id = newId("med"),
            title = cleanTitle,
            description = cleanDesc,
            mediaUrl = resolvedUrl,
            mediaUploadSessionId = uploadSessionId,
            thumbnailKey = if (contentType == "audio") "audio" else "documentary",
            contentType = contentType,
            contentRating = contentRating,
            category = cleanCategory,
            tags = cleanTags,
            language = cleanLang,
            durationSeconds = durationSeconds,
            creatorChannelId = channel.id,
            creatorMemberId = ownerId,
            status = "pending_review",
            submittedAt = now
        )
        updateState { state ->
            val updatedUploads = if (uploadSessionId.isNotBlank()) {
                state.uploadSessions.map {
                    if (it.id == uploadSessionId) it.copy(status = "submitted", mediaItemId = item.id) else it
                }
            } else state.uploadSessions
            state.copy(
                mediaItems = listOf(item) + state.mediaItems,
                uploadSessions = updatedUploads
            )
        }
        return item
    }

    suspend fun submitRightsDeclaration(
        mediaItemId: String,
        rightsBasis: String,
        rightsHolder: String,
        sourceDetails: String,
        validUntilMs: Long?,
        evidenceUrl: String
    ): RightsRecord {
        val s = _state.value
        val ownerId = requireMemberId(s)
        val media = s.mediaItems.firstOrNull { it.id == mediaItemId && it.creatorMemberId == ownerId }
            ?: throw IllegalArgumentException("Select one of your submitted media items.")
        require(RightsBases.all.any { it.first == rightsBasis }) { "Unsupported rights basis." }
        val cleanHolder = Validation.requiredText(rightsHolder, "Rights holder", 160)
        val cleanDetails = Validation.requiredText(sourceDetails, "Rights details", 2000)
        val cleanEvidence = Validation.optionalHttpsUrl(evidenceUrl, "Evidence URL")
        val now = System.currentTimeMillis()
        val existing = s.rightsRecords.firstOrNull { it.mediaItemId == mediaItemId }
        val priorHistory = existing?.let {
            (listOf("${it.status} on ${Validation.formatRelativeTime(it.declaredAt)}: ${it.reviewNote.ifBlank { it.rightsHolder }}") + it.reviewHistory).take(10)
        } ?: emptyList()

        val record = (existing?.copy(
            rightsBasis = rightsBasis,
            rightsHolder = cleanHolder,
            sourceDetails = cleanDetails,
            territories = listOf("WORLDWIDE"),
            validFrom = now,
            validUntil = validUntilMs,
            evidenceUrl = cleanEvidence,
            status = "pending_review",
            declaredAt = now,
            reviewedAt = null,
            reviewerMemberId = "",
            reviewNote = "",
            reviewHistory = priorHistory
        ) ?: RightsRecord(
            id = newId("rr"),
            mediaItemId = media.id,
            creatorMemberId = ownerId,
            rightsBasis = rightsBasis,
            rightsHolder = cleanHolder,
            sourceDetails = cleanDetails,
            territories = listOf("WORLDWIDE"),
            validFrom = now,
            validUntil = validUntilMs,
            evidenceUrl = cleanEvidence,
            status = "pending_review",
            declaredAt = now
        ))

        updateState { state ->
            val records = state.rightsRecords.filterNot { it.mediaItemId == mediaItemId } + record
            val items = state.mediaItems.map {
                if (it.id == mediaItemId) it.copy(rightsRecordId = record.id, rightsVerified = false) else it
            }
            state.copy(rightsRecords = records, mediaItems = items)
        }
        return record
    }

    suspend fun reviewRightsDeclaration(rightsId: String, decision: String, note: String) {
        val s = _state.value
        val reviewerId = requireSiteOwner(s)
        require(decision in listOf("verified", "rejected", "revoked")) { "Invalid review decision." }
        val existing = s.rightsRecords.firstOrNull { it.id == rightsId }
            ?: throw IllegalArgumentException("Rights record not found.")
        val now = System.currentTimeMillis()
        val updatedRecord = existing.copy(
            status = decision,
            reviewedAt = now,
            reviewerMemberId = reviewerId,
            reviewNote = Validation.optionalText(note, "Review note", 1000),
            reviewHistory = (listOf("${existing.status} -> $decision") + existing.reviewHistory).take(10)
        )
        updateState { state ->
            val records = state.rightsRecords.map { if (it.id == rightsId) updatedRecord else it }
            val items = state.mediaItems.map { media ->
                if (media.id == existing.mediaItemId) {
                    if (decision == "verified") {
                        media.copy(
                            rightsVerified = true,
                            rightsTerritories = existing.territories,
                            rightsValidUntil = existing.validUntil,
                            rightsRecordId = existing.id
                        )
                    } else {
                        media.copy(rightsVerified = false, rightsTerritories = emptyList())
                    }
                } else media
            }
            state.copy(rightsRecords = records, mediaItems = items)
        }
    }

    suspend fun moderateContent(mediaItemId: String, decision: String, note: String) {
        val s = _state.value
        requireSiteOwner(s)
        require(decision in listOf("published", "rejected", "removed")) { "Invalid moderation status." }
        val media = s.mediaItems.firstOrNull { it.id == mediaItemId }
            ?: throw IllegalArgumentException("Media item not found.")
        if (decision == "published") {
            require(Validation.isMediaRightsCurrent(media)) {
                "Verify a current worldwide rights declaration before publishing."
            }
        }
        val now = System.currentTimeMillis()
        updateState { state ->
            val items = state.mediaItems.map {
                if (it.id == mediaItemId) {
                    it.copy(
                        status = decision,
                        publishedAt = if (decision == "published") now else it.publishedAt,
                        moderationNote = Validation.optionalText(note, "Moderation note", 500)
                    )
                } else it
            }
            val streams = if (media.contentType == "livestream") {
                state.liveStreams.map { ls ->
                    if (ls.mediaItemId == mediaItemId && decision == "published") {
                        ls.copy(status = "live", startedAt = now, updatedAt = now)
                    } else if (ls.mediaItemId == mediaItemId && decision != "published") {
                        ls.copy(status = "cancelled", endedAt = now, updatedAt = now)
                    } else ls
                }
            } else state.liveStreams

            val newNotifs = if (media.contentType == "livestream" && decision == "published") {
                state.creatorFollows.filter { it.creatorChannelId == media.creatorChannelId }.map { follow ->
                    val key = "live:${media.id}:${follow.memberId}"
                    NotificationItem(
                        id = newId("notif"),
                        notificationKey = key,
                        recipientMemberId = follow.memberId,
                        actorMemberId = media.creatorMemberId,
                        type = "new_live_stream",
                        mediaItemId = media.id,
                        creatorChannelId = media.creatorChannelId,
                        sourceId = media.id,
                        message = "A followed creator is live: ${media.title}",
                        createdAt = now
                    )
                }
            } else emptyList()

            state.copy(
                mediaItems = items,
                liveStreams = streams,
                notifications = newNotifs + state.notifications
            )
        }
    }

    suspend fun toggleLike(mediaItemId: String) {
        val memberId = requireMemberId()
        val key = "$mediaItemId:$memberId"
        updateState { s ->
            val exists = s.mediaLikes.any { it.likeKey == key }
            val nextLikes = if (exists) {
                s.mediaLikes.filterNot { it.likeKey == key }
            } else {
                s.mediaLikes + MediaLike(key, mediaItemId, memberId)
            }
            s.copy(mediaLikes = nextLikes)
        }
    }

    suspend fun toggleWatchlist(mediaItemId: String) {
        val memberId = requireMemberId()
        updateState { s ->
            val exists = s.watchlist.any { it.memberId == memberId && it.mediaItemId == mediaItemId }
            val next = if (exists) {
                s.watchlist.filterNot { it.memberId == memberId && it.mediaItemId == mediaItemId }
            } else {
                listOf(WatchlistEntry(memberId, mediaItemId)) + s.watchlist
            }
            s.copy(watchlist = next)
        }
    }

    suspend fun toggleFollow(creatorChannelId: String) {
        val s = _state.value
        val memberId = requireMemberId(s)
        val channel = s.creatorChannels.firstOrNull { it.id == creatorChannelId }
            ?: throw IllegalArgumentException("Creator channel not found.")
        require(channel.memberId != memberId) { "A channel cannot follow itself." }

        updateState { state ->
            val exists = state.creatorFollows.any { it.memberId == memberId && it.creatorChannelId == creatorChannelId }
            if (exists) {
                state.copy(
                    creatorFollows = state.creatorFollows.filterNot {
                        it.memberId == memberId && it.creatorChannelId == creatorChannelId
                    }
                )
            } else {
                val follow = CreatorFollow(memberId, creatorChannelId)
                val notif = NotificationItem(
                    id = newId("notif"),
                    notificationKey = "follow:$creatorChannelId:$memberId:${System.currentTimeMillis() / 60000}",
                    recipientMemberId = channel.memberId,
                    actorMemberId = memberId,
                    type = "new_follower",
                    creatorChannelId = creatorChannelId,
                    sourceId = "$memberId:$creatorChannelId",
                    message = "${state.activeRole.displayName} followed ${channel.name}.",
                    createdAt = System.currentTimeMillis()
                )
                state.copy(
                    creatorFollows = listOf(follow) + state.creatorFollows,
                    notifications = listOf(notif) + state.notifications
                )
            }
        }
    }

    suspend fun recordPlaybackProgress(mediaItemId: String, positionSeconds: Int, durationSeconds: Int) {
        val memberId = requireMemberId()
        val safeDuration = durationSeconds.coerceAtLeast(1)
        val safePos = positionSeconds.coerceIn(0, safeDuration)
        val completed = safePos >= (safeDuration * 0.92).toInt()
        updateState { s ->
            val media = s.mediaItems.firstOrNull { it.id == mediaItemId } ?: return@updateState s
            val existing = s.playbackProgress.firstOrNull { it.memberId == memberId && it.mediaItemId == mediaItemId }
            val delta = (safePos - (existing?.positionSeconds ?: 0)).coerceAtLeast(0)
            val entry = PlaybackProgress(
                memberId = memberId,
                mediaItemId = mediaItemId,
                positionSeconds = safePos,
                durationSeconds = safeDuration,
                completed = completed,
                lastPlayedAt = System.currentTimeMillis(),
                watchTimeSeconds = (existing?.watchTimeSeconds ?: 0) + delta
            )
            val nextProgress = listOf(entry) + s.playbackProgress.filterNot {
                it.memberId == memberId && it.mediaItemId == mediaItemId
            }
            val existingMetric = s.mediaMetrics.firstOrNull { it.mediaItemId == mediaItemId }
            val nextMetric = (existingMetric?.copy(
                playbackStarts = existingMetric.playbackStarts + if (existing == null) 1 else 0,
                watchTimeSeconds = existingMetric.watchTimeSeconds + delta,
                completions = existingMetric.completions + if (completed && existing?.completed != true) 1 else 0,
                updatedAt = System.currentTimeMillis()
            ) ?: MediaMetric(
                mediaItemId = mediaItemId,
                creatorChannelId = media.creatorChannelId,
                playbackStarts = 1,
                watchTimeSeconds = delta.coerceAtLeast(15),
                completions = if (completed) 1 else 0
            ))
            s.copy(
                playbackProgress = nextProgress,
                mediaMetrics = s.mediaMetrics.filterNot { it.mediaItemId == mediaItemId } + nextMetric
            )
        }
    }

    suspend fun addComment(mediaItemId: String, body: String): MediaComment {
        val s = _state.value
        val memberId = requireMemberId(s)
        val cleanBody = Validation.requiredText(body, "Comment", 2000)
        val media = s.mediaItems.firstOrNull { it.id == mediaItemId && it.status == "published" }
            ?: throw IllegalArgumentException("Published media was not found.")
        val now = System.currentTimeMillis()
        val comment = MediaComment(
            id = newId("cmt"),
            mediaItemId = mediaItemId,
            memberId = memberId,
            authorName = s.activeRole.displayName,
            body = cleanBody,
            status = "published",
            createdAt = now,
            updatedAt = now
        )
        updateState { state ->
            val notifs = if (media.creatorMemberId != memberId) {
                listOf(
                    NotificationItem(
                        id = newId("notif"),
                        notificationKey = "comment:$mediaItemId:${comment.id}",
                        recipientMemberId = media.creatorMemberId,
                        actorMemberId = memberId,
                        type = "new_comment",
                        mediaItemId = mediaItemId,
                        creatorChannelId = media.creatorChannelId,
                        sourceId = comment.id,
                        message = "New comment on \"${media.title}\".",
                        createdAt = now
                    )
                ) + state.notifications
            } else state.notifications
            state.copy(
                mediaComments = listOf(comment) + state.mediaComments,
                notifications = notifs
            )
        }
        return comment
    }

    suspend fun editComment(commentId: String, body: String) {
        val memberId = requireMemberId()
        val cleanBody = Validation.requiredText(body, "Comment", 2000)
        updateState { s ->
            val updated = s.mediaComments.map {
                if (it.id == commentId && it.memberId == memberId) {
                    it.copy(body = cleanBody, status = "pending_review", updatedAt = System.currentTimeMillis())
                } else it
            }
            s.copy(mediaComments = updated)
        }
    }

    suspend fun deleteComment(commentId: String) {
        val memberId = requireMemberId()
        updateState { s ->
            s.copy(mediaComments = s.mediaComments.filterNot { it.id == commentId && it.memberId == memberId })
        }
    }

    suspend fun moderateComment(commentId: String, status: String, note: String, channelOwnerOnly: Boolean) {
        val s = _state.value
        val actorId = requireMemberId(s)
        require(status in listOf("published", "removed")) { "Status must be published or removed." }
        val comment = s.mediaComments.firstOrNull { it.id == commentId }
            ?: throw IllegalArgumentException("Comment not found.")
        val media = s.mediaItems.firstOrNull { it.id == comment.mediaItemId }
            ?: throw IllegalArgumentException("Associated media not found.")
        if (channelOwnerOnly) {
            val channel = s.creatorChannels.firstOrNull { it.id == media.creatorChannelId }
            require(channel?.memberId == actorId) { "Only the channel owner can moderate this comment." }
        } else {
            requireSiteOwner(s)
        }
        updateState { state ->
            state.copy(
                mediaComments = state.mediaComments.map {
                    if (it.id == commentId) {
                        it.copy(
                            status = status,
                            moderationNote = Validation.optionalText(note, "Note", 500),
                            updatedAt = System.currentTimeMillis()
                        )
                    } else it
                }
            )
        }
    }

    suspend fun reportContent(mediaItemId: String, reason: String, details: String): String {
        val s = _state.value
        val reporterId = requireMemberId(s)
        require(reason in ReportReasons.content) { "Unsupported report reason." }
        val media = s.mediaItems.firstOrNull { it.id == mediaItemId && it.status == "published" }
            ?: throw IllegalArgumentException("Only published media can be reported.")
        val existingOpen = s.contentReports.firstOrNull {
            it.mediaItemId == mediaItemId && it.reporterMemberId == reporterId && it.status == "open"
        }
        if (existingOpen != null) return "You already have an open report for this media."
        val cutoff = System.currentTimeMillis() - 86_400_000L
        val recentCount = s.contentReports.count { it.reporterMemberId == reporterId && it.createdAt >= cutoff }
        require(recentCount < 10) { "The content-report limit is ten reports per 24 hours." }
        val report = ContentReport(
            id = newId("cr"),
            mediaItemId = media.id,
            reporterMemberId = reporterId,
            reason = reason,
            details = Validation.optionalText(details, "Details", 2000)
        )
        updateState { it.copy(contentReports = listOf(report) + it.contentReports) }
        return "Content report submitted for moderation review."
    }

    suspend fun resolveContentReport(reportId: String, resolution: String, note: String) {
        val s = _state.value
        val reviewerId = requireSiteOwner(s)
        val report = s.contentReports.firstOrNull { it.id == reportId }
            ?: throw IllegalArgumentException("Report not found.")
        val now = System.currentTimeMillis()
        updateState { state ->
            val nextReports = state.contentReports.map {
                if (it.id == reportId) {
                    it.copy(
                        status = if (resolution == "dismissed") "dismissed" else "resolved",
                        reviewedAt = now,
                        reviewedBy = reviewerId,
                        resolution = resolution,
                        moderationNote = Validation.optionalText(note, "Note", 500)
                    )
                } else it
            }
            val nextMedia = if (resolution == "remove_media") {
                state.mediaItems.map {
                    if (it.id == report.mediaItemId) it.copy(status = "removed", moderationNote = "Removed via report resolution.") else it
                }
            } else state.mediaItems
            state.copy(contentReports = nextReports, mediaItems = nextMedia)
        }
    }

    suspend fun createPlaylist(title: String, description: String, visibility: String): MediaPlaylist {
        val s = _state.value
        val ownerId = requireMemberId(s)
        val channel = getMyChannel(s)
            ?: saveMyChannel(s.activeRole.displayName, s.activeRole.displayName.lowercase().replace(" ", "_"), "Creator channel", "", "")
        val cleanTitle = Validation.requiredText(title, "Playlist title", 100)
        val cleanDesc = Validation.optionalText(description, "Description", 2000)
        require(visibility in listOf("public", "unlisted", "private")) { "Invalid visibility." }
        val now = System.currentTimeMillis()
        val playlist = MediaPlaylist(
            id = newId("pl"),
            creatorChannelId = channel.id,
            creatorMemberId = ownerId,
            title = cleanTitle,
            description = cleanDesc,
            visibility = visibility,
            createdAt = now,
            updatedAt = now
        )
        updateState { it.copy(playlists = listOf(playlist) + it.playlists) }
        return playlist
    }

    suspend fun deletePlaylist(playlistId: String) {
        val ownerId = requireMemberId()
        updateState { s ->
            val owned = s.playlists.firstOrNull { it.id == playlistId && it.creatorMemberId == ownerId }
                ?: return@updateState s
            s.copy(
                playlists = s.playlists.filterNot { it.id == owned.id },
                playlistItems = s.playlistItems.filterNot { it.playlistId == owned.id }
            )
        }
    }

    suspend fun addMediaToPlaylist(playlistId: String, mediaItemId: String) {
        val ownerId = requireMemberId()
        val key = "$playlistId:$mediaItemId"
        updateState { s ->
            val playlist = s.playlists.firstOrNull { it.id == playlistId && it.creatorMemberId == ownerId }
                ?: throw IllegalArgumentException("Playlist not found.")
            if (s.playlistItems.any { it.itemKey == key }) return@updateState s
            val pos = s.playlistItems.count { it.playlistId == playlistId }
            val item = PlaylistItem(playlistId, mediaItemId, key, pos)
            s.copy(
                playlistItems = s.playlistItems + item,
                playlists = s.playlists.map { if (it.id == playlist.id) it.copy(updatedAt = System.currentTimeMillis()) else it }
            )
        }
    }

    suspend fun removeMediaFromPlaylist(playlistId: String, mediaItemId: String) {
        val ownerId = requireMemberId()
        updateState { s ->
            if (s.playlists.none { it.id == playlistId && it.creatorMemberId == ownerId }) return@updateState s
            val remaining = s.playlistItems
                .filterNot { it.playlistId == playlistId && it.mediaItemId == mediaItemId }
            val reindexed = remaining.filter { it.playlistId == playlistId }
                .sortedBy { it.position }
                .mapIndexed { idx, item -> item.copy(position = idx) }
            val others = remaining.filterNot { it.playlistId == playlistId }
            s.copy(playlistItems = others + reindexed)
        }
    }

    suspend fun movePlaylistItem(playlistId: String, mediaItemId: String, direction: Int) {
        val ownerId = requireMemberId()
        updateState { s ->
            if (s.playlists.none { it.id == playlistId && it.creatorMemberId == ownerId }) return@updateState s
            val items = s.playlistItems.filter { it.playlistId == playlistId }.sortedBy { it.position }.toMutableList()
            val idx = items.indexOfFirst { it.mediaItemId == mediaItemId }
            val target = idx + direction
            if (idx < 0 || target !in items.indices) return@updateState s
            val tmp = items[idx]
            items[idx] = items[target]
            items[target] = tmp
            val reindexed = items.mapIndexed { i, it -> it.copy(position = i) }
            val others = s.playlistItems.filterNot { it.playlistId == playlistId }
            s.copy(playlistItems = others + reindexed)
        }
    }

    suspend fun sendLiveChatMessage(streamId: String, rawBody: String): LiveChatMessage {
        val s = _state.value
        val senderId = requireMemberId(s)
        val body = Validation.validateChatBody(rawBody)
        val stream = s.liveStreams.firstOrNull { it.id == streamId && it.status == "live" }
            ?: throw IllegalStateException("Live chat is available only while the stream is live.")
        val media = s.mediaItems.firstOrNull { it.id == stream.mediaItemId && it.status == "published" }
            ?: throw IllegalStateException("Live chat is unavailable because this stream is not published.")
        require(Validation.isMediaRightsCurrent(media)) {
            "Live chat is unavailable because distribution rights are not current."
        }

        val now = System.currentTimeMillis()
        // Auto-expire elapsed timeouts
        val updatedBans = s.liveChatBans.map { ban ->
            if (ban.creatorChannelId == stream.creatorChannelId && ban.status == "active" &&
                ban.expiresAt != null && ban.expiresAt <= now
            ) ban.copy(status = "expired") else ban
        }
        val activeBan = updatedBans.firstOrNull {
            it.creatorChannelId == stream.creatorChannelId && it.bannedMemberId == senderId && it.status == "active"
        }
        if (activeBan != null) {
            throw IllegalStateException(
                if (activeBan.expiresAt != null) "This account is timed out from this creator channel live chat."
                else "This account is banned from this creator channel live chat."
            )
        }

        val cutoff = now - 10_000L
        val recentCount = s.liveChatMessages.count {
            it.liveStreamId == streamId && it.senderMemberId == senderId && it.createdAt >= cutoff
        }
        require(recentCount < 5) { "The live-chat rate limit is five messages per ten seconds." }

        val message = LiveChatMessage(
            id = newId("chat"),
            liveStreamId = streamId,
            mediaItemId = stream.mediaItemId,
            creatorChannelId = stream.creatorChannelId,
            senderMemberId = senderId,
            senderName = s.activeRole.displayName,
            body = body,
            status = "published",
            createdAt = now
        )
        updateState { state ->
            state.copy(
                liveChatBans = updatedBans,
                liveChatMessages = state.liveChatMessages + message
            )
        }
        return message
    }

    suspend fun removeChatMessage(messageId: String, note: String = "") {
        val s = _state.value
        val actorId = requireMemberId(s)
        val msg = s.liveChatMessages.firstOrNull { it.id == messageId && it.status == "published" }
            ?: throw IllegalArgumentException("Message not available for moderation.")
        val channel = s.creatorChannels.firstOrNull { it.id == msg.creatorChannelId }
        require(s.activeRole.isSiteOwner || channel?.memberId == actorId) {
            "Only the channel owner or site owner can remove live-chat messages."
        }
        updateState { state ->
            state.copy(
                liveChatMessages = state.liveChatMessages.map {
                    if (it.id == messageId) {
                        it.copy(
                            status = "removed",
                            moderatedAt = System.currentTimeMillis(),
                            moderatedBy = actorId,
                            moderationNote = note.take(500)
                        )
                    } else it
                }
            )
        }
    }

    suspend fun reportChatMessage(messageId: String, reason: String, details: String = ""): String {
        val s = _state.value
        val reporterId = requireMemberId(s)
        require(reason in ReportReasons.liveChat) { "Unsupported live-chat report reason." }
        val msg = s.liveChatMessages.firstOrNull { it.id == messageId && it.status == "published" }
            ?: throw IllegalArgumentException("Only published live-chat messages can be reported.")
        require(msg.senderMemberId != reporterId) { "You cannot report your own message." }
        val dup = s.liveChatReports.any {
            it.chatMessageId == messageId && it.reporterMemberId == reporterId && it.status == "open"
        }
        if (dup) return "You already have an open report for this message."
        val cutoff = System.currentTimeMillis() - 86_400_000L
        require(s.liveChatReports.count { it.reporterMemberId == reporterId && it.createdAt >= cutoff } < 10) {
            "Limit is ten live-chat reports per 24 hours."
        }
        val report = LiveChatReport(
            id = newId("lcr"),
            liveStreamId = msg.liveStreamId,
            chatMessageId = msg.id,
            creatorChannelId = msg.creatorChannelId,
            reporterMemberId = reporterId,
            reason = reason,
            details = details.take(2000)
        )
        updateState { it.copy(liveChatReports = listOf(report) + it.liveChatReports) }
        return "Live-chat message reported."
    }

    suspend fun resolveLiveChatReport(reportId: String, resolution: String, note: String) {
        val s = _state.value
        val reviewerId = requireSiteOwner(s)
        val report = s.liveChatReports.firstOrNull { it.id == reportId }
            ?: throw IllegalArgumentException("Report not found.")
        val now = System.currentTimeMillis()
        updateState { state ->
            val nextReports = state.liveChatReports.map {
                if (it.id == reportId) {
                    it.copy(
                        status = if (resolution == "no_action") "dismissed" else "resolved",
                        reviewedAt = now,
                        reviewedBy = reviewerId,
                        resolution = resolution,
                        reviewNote = note.take(1000)
                    )
                } else it
            }
            val nextMsgs = if (resolution == "remove_message") {
                state.liveChatMessages.map {
                    if (it.id == report.chatMessageId) {
                        it.copy(status = "removed", moderatedAt = now, moderatedBy = reviewerId, moderationNote = note.take(500))
                    } else it
                }
            } else state.liveChatMessages
            state.copy(liveChatReports = nextReports, liveChatMessages = nextMsgs)
        }
    }

    suspend fun banChatMember(channelId: String, bannedMemberId: String, displayName: String, durationMinutes: Int, reason: String) {
        val s = _state.value
        val actorId = requireMemberId(s)
        val channel = s.creatorChannels.firstOrNull { it.id == channelId }
            ?: throw IllegalArgumentException("Channel not found.")
        require(s.activeRole.isSiteOwner || channel.memberId == actorId) {
            "Only the channel owner can manage live-chat restrictions."
        }
        require(durationMinutes in 0..43_200) { "Timeout must be 1–43,200 minutes, or 0 for permanent ban." }
        val now = System.currentTimeMillis()
        val ban = LiveChatBan(
            id = newId("ban"),
            creatorChannelId = channelId,
            bannedMemberId = bannedMemberId,
            bannedDisplayName = displayName,
            moderatorMemberId = actorId,
            reason = reason.take(500),
            status = "active",
            createdAt = now,
            expiresAt = if (durationMinutes > 0) now + durationMinutes * 60_000L else null
        )
        updateState { it.copy(liveChatBans = listOf(ban) + it.liveChatBans) }
    }

    suspend fun liftChatBan(banId: String, liftReason: String = "Lifted by moderator") {
        val s = _state.value
        val actorId = requireMemberId(s)
        updateState { state ->
            state.copy(
                liveChatBans = state.liveChatBans.map {
                    if (it.id == banId) {
                        it.copy(
                            status = "lifted",
                            liftedAt = System.currentTimeMillis(),
                            liftedBy = actorId,
                            liftReason = liftReason.take(500)
                        )
                    } else it
                }
            )
        }
    }

    suspend fun createLiveStream(
        title: String,
        description: String,
        contentRating: String,
        category: String,
        songRequestsEnabled: Boolean,
        priceMinor: Long,
        currency: String,
        paymentInstructions: String
    ): LiveStream {
        val s = _state.value
        val ownerId = requireMemberId(s)
        val channel = getMyChannel(s)
            ?: throw IllegalStateException("Create a creator channel before starting a live broadcast.")
        val hasActive = s.liveStreams.any {
            it.creatorChannelId == channel.id && it.status in listOf("awaiting_moderation", "ready", "live")
        }
        require(!hasActive) {
            "This channel already has a live-stream session awaiting review or currently active."
        }
        val cleanTitle = Validation.requiredText(title, "Stream title", 120)
        val cleanDesc = Validation.optionalText(description, "Description", 2000)
        require(contentRating in ContentRatings.allWithUnrated) { "Unsupported content rating." }
        val cleanCategory = Validation.optionalText(category, "Category", 50).ifEmpty { "Live" }
        var cleanPrice = 0L
        var cleanCurrency = "USD"
        var cleanInstructions = ""
        if (songRequestsEnabled) {
            require(priceMinor in 1L..100_000_000L) { "Song-request price must be greater than zero." }
            cleanPrice = priceMinor
            cleanCurrency = Validation.validateCurrency(currency)
            cleanInstructions = Validation.requiredText(paymentInstructions, "Payment instructions", 2000)
        }

        val path = UUID.randomUUID().toString().replace("-", "").take(16)
        val streamKey = UUID.randomUUID().toString().replace("-", "")
        val now = System.currentTimeMillis()
        val mediaId = newId("med")
        val media = MediaItem(
            id = mediaId,
            title = cleanTitle,
            description = cleanDesc,
            mediaUrl = "",
            thumbnailKey = "live",
            contentType = "livestream",
            contentRating = contentRating,
            category = cleanCategory,
            tags = listOf("live"),
            creatorChannelId = channel.id,
            creatorMemberId = ownerId,
            status = "pending_review",
            submittedAt = now
        )
        val stream = LiveStream(
            id = newId("live"),
            streamPath = path,
            streamKeyHash = sha256(streamKey),
            creatorChannelId = channel.id,
            creatorMemberId = ownerId,
            mediaItemId = mediaId,
            status = "awaiting_moderation",
            protocol = "RTMPS",
            ingestUrl = "rtmps://ingest.myoutlet.example/live/$path?key=$streamKey",
            createdAt = now,
            updatedAt = now,
            songRequestsEnabled = songRequestsEnabled,
            songRequestPriceMinor = cleanPrice,
            songRequestCurrency = cleanCurrency,
            songRequestPaymentInstructions = cleanInstructions
        )
        updateState {
            it.copy(
                mediaItems = listOf(media) + it.mediaItems,
                liveStreams = listOf(stream) + it.liveStreams
            )
        }
        return stream
    }

    suspend fun endLiveStream(streamId: String) {
        val s = _state.value
        val actorId = requireMemberId(s)
        val stream = s.liveStreams.firstOrNull { it.id == streamId }
            ?: throw IllegalArgumentException("Live stream not found.")
        require(s.activeRole.isSiteOwner || stream.creatorMemberId == actorId) {
            "Only the stream owner can end this broadcast."
        }
        val now = System.currentTimeMillis()
        updateState { state ->
            state.copy(
                liveStreams = state.liveStreams.map {
                    if (it.id == streamId) it.copy(status = "ended", endedAt = now, updatedAt = now) else it
                },
                songRequests = state.songRequests.map {
                    if (it.liveStreamId == streamId && it.status in listOf("queued", "pending_payment")) {
                        it.copy(status = "cancelled")
                    } else it
                },
                songRequestPayments = state.songRequestPayments.map {
                    if (it.liveStreamId == streamId && it.status == "pending_confirmation") {
                        it.copy(status = "cancelled", reviewedAt = now, reviewedByMemberId = actorId, reviewNote = "Cancelled when stream ended.")
                    } else it
                }
            )
        }
    }

    suspend fun submitSongRequestBatch(
        streamId: String,
        tracks: List<NoiseGroundTrack>,
        paymentMethod: String,
        paymentReference: String
    ): SongRequestPayment {
        val s = _state.value
        val memberId = requireMemberId(s)
        val stream = s.liveStreams.firstOrNull { it.id == streamId && it.status == "live" && it.songRequestsEnabled }
            ?: throw IllegalStateException("Song requests are not open for this live stream.")
        require(tracks.isNotEmpty() && tracks.size <= 5) { "Select between 1 and 5 songs." }
        val cleanMethod = Validation.requiredText(paymentMethod, "Payment method", 100)
        val cleanRef = Validation.requiredText(paymentReference, "Payment reference", 250)

        val activeForStream = s.songRequests.count {
            it.liveStreamId == streamId && it.status in listOf("pending_payment", "queued")
        }
        require(activeForStream + tracks.size <= 50) { "This stream's song queue is full (50 max)." }
        val viewerActive = s.songRequests.count {
            it.liveStreamId == streamId && it.requesterMemberId == memberId && it.status in listOf("pending_payment", "queued")
        }
        require(viewerActive + tracks.size <= 5) { "You can have at most 5 active song requests per stream." }

        val now = System.currentTimeMillis()
        val batchId = newId("srp")
        val requests = tracks.map { track ->
            SongRequest(
                id = newId("sr"),
                title = track.title,
                artist = track.artistName,
                creatorChannelId = stream.creatorChannelId,
                liveStreamId = streamId,
                requesterMemberId = memberId,
                sourceService = "SilentGround",
                sourceTrackId = track.trackId,
                paymentBatchId = batchId,
                paymentAmountMinor = stream.songRequestPriceMinor,
                paymentCurrency = stream.songRequestCurrency,
                status = "pending_payment",
                createdAt = now
            )
        }
        val payment = SongRequestPayment(
            id = batchId,
            liveStreamId = streamId,
            creatorChannelId = stream.creatorChannelId,
            requesterMemberId = memberId,
            requesterName = s.activeRole.displayName,
            amountMinor = stream.songRequestPriceMinor * tracks.size,
            currency = stream.songRequestCurrency,
            paymentMethod = cleanMethod,
            paymentReference = cleanRef,
            requestIds = requests.map { it.id },
            status = "pending_confirmation",
            createdAt = now
        )
        val notif = NotificationItem(
            id = newId("notif"),
            notificationKey = "song:$batchId",
            recipientMemberId = stream.creatorMemberId,
            actorMemberId = memberId,
            type = "song_request",
            mediaItemId = stream.mediaItemId,
            creatorChannelId = stream.creatorChannelId,
            sourceId = batchId,
            message = "${s.activeRole.displayName} submitted ${tracks.size} song request(s) awaiting payment confirmation.",
            createdAt = now
        )
        updateState {
            it.copy(
                songRequests = it.songRequests + requests,
                songRequestPayments = listOf(payment) + it.songRequestPayments,
                notifications = listOf(notif) + it.notifications
            )
        }
        return payment
    }

    suspend fun reviewSongRequestPayment(batchId: String, confirm: Boolean, note: String) {
        val s = _state.value
        val actorId = requireMemberId(s)
        val batch = s.songRequestPayments.firstOrNull { it.id == batchId }
            ?: throw IllegalArgumentException("Payment batch not found.")
        val now = System.currentTimeMillis()
        updateState { state ->
            state.copy(
                songRequestPayments = state.songRequestPayments.map {
                    if (it.id == batchId) {
                        it.copy(
                            status = if (confirm) "confirmed" else "rejected",
                            reviewedByMemberId = actorId,
                            reviewedAt = now,
                            reviewNote = note.take(500)
                        )
                    } else it
                },
                songRequests = state.songRequests.map {
                    if (it.paymentBatchId == batchId) {
                        it.copy(status = if (confirm) "queued" else "cancelled")
                    } else it
                }
            )
        }
    }

    suspend fun setSongRequestStatus(requestId: String, status: String) {
        requireMemberId()
        require(status in listOf("played", "skipped", "cancelled")) { "Invalid song status." }
        updateState { state ->
            state.copy(
                songRequests = state.songRequests.map {
                    if (it.id == requestId) it.copy(status = status) else it
                }
            )
        }
    }

    suspend fun markNotificationRead(notificationId: String) {
        val viewerId = requireMemberId()
        updateState { s ->
            s.copy(
                notifications = s.notifications.map {
                    if (it.id == notificationId && it.recipientMemberId == viewerId && it.readAt == null) {
                        it.copy(readAt = System.currentTimeMillis())
                    } else it
                }
            )
        }
    }

    suspend fun markAllNotificationsRead() {
        val viewerId = requireMemberId()
        val now = System.currentTimeMillis()
        updateState { s ->
            s.copy(
                notifications = s.notifications.map {
                    if (it.recipientMemberId == viewerId && it.readAt == null) it.copy(readAt = now) else it
                }
            )
        }
    }
}
