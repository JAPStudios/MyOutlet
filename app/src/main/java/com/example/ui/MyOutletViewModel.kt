package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DISCOVER("Discover"),
    LIVE("Live"),
    CREATORS("Creators"),
    LIBRARY("Library"),
    STUDIO("Studio")
}

data class MyOutletUiState(
    val db: AppDatabaseState = AppDatabaseState(),
    val activeTab: AppTab = AppTab.DISCOVER,
    val searchQuery: String = "",
    val selectedFormat: String = "all", // "all", "video", "audio"
    val selectedRatingFilter: String = "all",
    val hideUnrated: Boolean = false,
    val creatorSearchQuery: String = "",
    val activeMediaId: String? = null,
    val activeLiveStreamId: String? = null,
    val activeCreatorHandle: String? = null,
    val showSongRequestStreamId: String? = null,
    val showFaq: Boolean = false,
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false,
    val isLoaded: Boolean = false
)

class MyOutletViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MyOutletRepository(application)

    private val _ui = MutableStateFlow(MyOutletUiState())
    val uiState: StateFlow<MyOutletUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            repository.load()
            repository.state.collect { db ->
                val pref = repository.getCurrentPreference(db)
                _ui.update { current ->
                    current.copy(
                        db = db,
                        isLoaded = true,
                        selectedRatingFilter = if (!current.isLoaded && db.activeRole.isSignedIn && pref.maxContentRating != "TV-MA") {
                            pref.maxContentRating
                        } else {
                            current.selectedRatingFilter
                        },
                        hideUnrated = if (!current.isLoaded && db.activeRole.isSignedIn) pref.hideUnrated else current.hideUnrated
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _ui.update { it.copy(activeTab = tab) }
    }

    fun updateSearch(query: String) {
        _ui.update { it.copy(searchQuery = query) }
    }

    fun updateFormat(format: String) {
        _ui.update { it.copy(selectedFormat = format) }
    }

    fun updateRatingFilter(rating: String) {
        _ui.update { it.copy(selectedRatingFilter = rating) }
        val role = _ui.value.db.activeRole
        if (role.isSignedIn) {
            val savedRating = if (rating in ContentRatings.ordered) rating else "TV-MA"
            runAction {
                repository.saveViewingPreferences(savedRating, _ui.value.hideUnrated)
                if (rating == "all") "Rating filter cleared." else "Content-rating preference saved ($rating)."
            }
        }
    }

    fun updateHideUnrated(hide: Boolean) {
        _ui.update { it.copy(hideUnrated = hide) }
        val role = _ui.value.db.activeRole
        if (role.isSignedIn) {
            val currentMax = _ui.value.selectedRatingFilter.takeIf { it in ContentRatings.ordered } ?: "TV-MA"
            runAction {
                repository.saveViewingPreferences(currentMax, hide)
                if (hide) "Unrated items hidden." else "Unrated items shown."
            }
        }
    }

    fun updateCreatorSearch(query: String) {
        _ui.update { it.copy(creatorSearchQuery = query) }
    }

    fun openMedia(mediaId: String) {
        val stream = _ui.value.db.liveStreams.firstOrNull { it.mediaItemId == mediaId && it.status == "live" }
        _ui.update { it.copy(activeMediaId = mediaId, activeLiveStreamId = stream?.id) }
    }

    fun openLiveStream(streamId: String) {
        val stream = _ui.value.db.liveStreams.firstOrNull { it.id == streamId } ?: return
        _ui.update { it.copy(activeMediaId = stream.mediaItemId, activeLiveStreamId = stream.id) }
    }

    fun closePlayer() {
        _ui.update { it.copy(activeMediaId = null, activeLiveStreamId = null, showSongRequestStreamId = null) }
    }

    fun openCreatorProfile(handle: String) {
        _ui.update { it.copy(activeCreatorHandle = handle) }
    }

    fun closeCreatorProfile() {
        _ui.update { it.copy(activeCreatorHandle = null) }
    }

    fun openSongRequests(streamId: String) {
        _ui.update { it.copy(showSongRequestStreamId = streamId) }
    }

    fun closeSongRequests() {
        _ui.update { it.copy(showSongRequestStreamId = null) }
    }

    fun setShowFaq(show: Boolean) {
        _ui.update { it.copy(showFaq = show) }
    }

    fun clearStatus() {
        _ui.update { it.copy(statusMessage = null, isErrorStatus = false) }
    }

    fun switchRole(role: SessionRole) {
        runAction {
            repository.switchRole(role)
            "Switched session to ${role.label} (${role.displayName})."
        }
    }

    fun toggleLike(mediaId: String) = runAction {
        repository.toggleLike(mediaId)
        null
    }

    fun toggleWatchlist(mediaId: String) = runAction {
        val memberId = _ui.value.db.activeRole.memberId
        val wasSaved = memberId != null && _ui.value.db.watchlist.any { it.memberId == memberId && it.mediaItemId == mediaId }
        repository.toggleWatchlist(mediaId)
        if (wasSaved) "Removed from watchlist." else "Saved to watchlist."
    }

    fun toggleFollow(channelId: String) = runAction {
        val memberId = _ui.value.db.activeRole.memberId
        val wasFollowing = memberId != null && _ui.value.db.creatorFollows.any { it.memberId == memberId && it.creatorChannelId == channelId }
        repository.toggleFollow(channelId)
        if (wasFollowing) "Unfollowed channel." else "Following channel."
    }

    fun recordProgress(mediaId: String, positionSec: Int, durationSec: Int) {
        if (!_ui.value.db.activeRole.isSignedIn) return
        viewModelScope.launch {
            runCatching { repository.recordPlaybackProgress(mediaId, positionSec, durationSec) }
        }
    }

    fun addComment(mediaId: String, body: String, onSuccess: () -> Unit = {}) = runAction {
        repository.addComment(mediaId, body)
        onSuccess()
        "Comment posted."
    }

    fun editComment(commentId: String, body: String) = runAction {
        repository.editComment(commentId, body)
        "Comment updated and queued for review."
    }

    fun deleteComment(commentId: String) = runAction {
        repository.deleteComment(commentId)
        "Comment deleted."
    }

    fun moderateComment(commentId: String, status: String, note: String, channelOwnerOnly: Boolean) = runAction {
        repository.moderateComment(commentId, status, note, channelOwnerOnly)
        "Comment marked $status."
    }

    fun reportContent(mediaId: String, reason: String, details: String) = runAction {
        repository.reportContent(mediaId, reason, details)
    }

    fun resolveContentReport(reportId: String, resolution: String, note: String) = runAction {
        repository.resolveContentReport(reportId, resolution, note)
        "Report resolved ($resolution)."
    }

    fun createPlaylist(title: String, description: String, visibility: String, onSuccess: () -> Unit = {}) = runAction {
        repository.createPlaylist(title, description, visibility)
        onSuccess()
        "Playlist created."
    }

    fun deletePlaylist(playlistId: String) = runAction {
        repository.deletePlaylist(playlistId)
        "Playlist deleted."
    }

    fun addToPlaylist(playlistId: String, mediaId: String) = runAction {
        repository.addMediaToPlaylist(playlistId, mediaId)
        "Added to playlist."
    }

    fun removeFromPlaylist(playlistId: String, mediaId: String) = runAction {
        repository.removeMediaFromPlaylist(playlistId, mediaId)
        "Removed from playlist."
    }

    fun movePlaylistItem(playlistId: String, mediaId: String, direction: Int) = runAction {
        repository.movePlaylistItem(playlistId, mediaId, direction)
        null
    }

    fun sendChat(streamId: String, body: String, onSuccess: () -> Unit = {}) = runAction {
        repository.sendLiveChatMessage(streamId, body)
        onSuccess()
        null
    }

    fun removeChatMessage(messageId: String) = runAction {
        repository.removeChatMessage(messageId, "Removed by moderator")
        "Chat message removed."
    }

    fun reportChatMessage(messageId: String, reason: String) = runAction {
        repository.reportChatMessage(messageId, reason)
    }

    fun resolveChatReport(reportId: String, resolution: String, note: String) = runAction {
        repository.resolveLiveChatReport(reportId, resolution, note)
        "Live-chat report resolved."
    }

    fun banChatMember(channelId: String, memberId: String, displayName: String, minutes: Int, reason: String) = runAction {
        repository.banChatMember(channelId, memberId, displayName, minutes, reason)
        if (minutes > 0) "Member timed out for $minutes min." else "Member permanently banned from chat."
    }

    fun liftChatBan(banId: String) = runAction {
        repository.liftChatBan(banId)
        "Chat restriction lifted."
    }

    fun saveChannel(name: String, handle: String, desc: String, website: String, socials: String) = runAction {
        repository.saveMyChannel(name, handle, desc, website, socials)
        "Channel profile saved."
    }

    fun recordPickedVideo(fileName: String, sizeBytes: Long, fileUri: String, onReady: (MediaUploadSession) -> Unit) = runAction {
        val session = repository.createUploadSession(fileName, sizeBytes, fileUri)
        onReady(session)
        "MP4 upload session ready: ${session.fileName}"
    }

    fun submitContent(
        title: String,
        desc: String,
        type: String,
        rating: String,
        category: String,
        tags: String,
        language: String,
        durationSeconds: Int,
        mediaUrl: String,
        uploadSessionId: String,
        onSuccess: () -> Unit = {}
    ) = runAction {
        repository.submitContent(title, desc, type, rating, category, tags, language, durationSeconds, mediaUrl, uploadSessionId)
        onSuccess()
        "Media submitted for moderation review."
    }

    fun submitRights(
        mediaItemId: String,
        basis: String,
        holder: String,
        details: String,
        validUntilMs: Long?,
        evidenceUrl: String,
        onSuccess: () -> Unit = {}
    ) = runAction {
        repository.submitRightsDeclaration(mediaItemId, basis, holder, details, validUntilMs, evidenceUrl)
        onSuccess()
        "Distribution rights declaration submitted."
    }

    fun reviewRights(rightsId: String, decision: String, note: String) = runAction {
        repository.reviewRightsDeclaration(rightsId, decision, note)
        "Rights declaration marked $decision."
    }

    fun moderateContent(mediaId: String, decision: String, note: String) = runAction {
        repository.moderateContent(mediaId, decision, note)
        "Submission marked $decision."
    }

    fun createLiveStream(
        title: String,
        desc: String,
        rating: String,
        category: String,
        songRequestsEnabled: Boolean,
        priceMinor: Long,
        currency: String,
        instructions: String,
        onSuccess: (LiveStream) -> Unit = {}
    ) = runAction {
        val created = repository.createLiveStream(title, desc, rating, category, songRequestsEnabled, priceMinor, currency, instructions)
        onSuccess(created)
        "Live broadcast submitted for owner approval."
    }

    fun endLiveStream(streamId: String) = runAction {
        repository.endLiveStream(streamId)
        "Live broadcast ended and pending song requests cancelled."
    }

    fun submitSongRequestBatch(
        streamId: String,
        tracks: List<NoiseGroundTrack>,
        method: String,
        reference: String,
        onSuccess: () -> Unit = {}
    ) = runAction {
        repository.submitSongRequestBatch(streamId, tracks, method, reference)
        onSuccess()
        "Song-request payment reference submitted for creator confirmation."
    }

    fun reviewSongPayment(batchId: String, confirm: Boolean, note: String) = runAction {
        repository.reviewSongRequestPayment(batchId, confirm, note)
        if (confirm) "Payment confirmed — songs added to live queue." else "Payment batch rejected."
    }

    fun setSongRequestStatus(requestId: String, status: String) = runAction {
        repository.setSongRequestStatus(requestId, status)
        "Song request marked $status."
    }

    fun markNotificationRead(id: String) = runAction {
        repository.markNotificationRead(id)
        null
    }

    fun markAllNotificationsRead() = runAction {
        repository.markAllNotificationsRead()
        "All notifications marked read."
    }

    fun showError(message: String) {
        _ui.update { it.copy(statusMessage = message, isErrorStatus = true) }
    }

    private fun runAction(block: suspend () -> String?) {
        viewModelScope.launch {
            try {
                val msg = block()
                if (msg != null) {
                    _ui.update { it.copy(statusMessage = msg, isErrorStatus = false) }
                }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        statusMessage = e.message ?: "The MyOutlet request could not be completed.",
                        isErrorStatus = true
                    )
                }
            }
        }
    }
}
