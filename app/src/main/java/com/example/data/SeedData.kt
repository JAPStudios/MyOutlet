package com.example.data

object SeedData {
    fun initial(): AppDatabaseState {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 86_400_000L

        val channels = listOf(
            CreatorChannel(
                id = "ch_studio_north",
                name = "Studio North",
                handle = "studio_north",
                description = "Independent filmmaking essays, behind-the-scenes lighting breakdowns, and evening live Q&A sessions.",
                memberId = SessionRole.CREATOR.memberId!!,
                avatarKey = "documentary",
                bannerKey = "hero",
                websiteUrl = "https://studionorth.example.org",
                socialLinks = listOf("https://social.example.org/studionorth"),
                createdAt = now - 30 * day,
                updatedAt = now - 2 * day
            ),
            CreatorChannel(
                id = "ch_signal_press",
                name = "Signal Press Audio",
                handle = "signal_press",
                description = "Long-form documentary podcasts, field recordings, and quiet sound design conversations.",
                memberId = "member_creator_02",
                avatarKey = "audio",
                bannerKey = "audio",
                websiteUrl = "https://signalpress.example.org",
                socialLinks = listOf("https://social.example.org/signalpress"),
                createdAt = now - 45 * day,
                updatedAt = now - 5 * day
            ),
            CreatorChannel(
                id = "ch_harbor_live",
                name = "Harbor Desk Live",
                handle = "harbor_live",
                description = "Weekly live audio engineering streams, acoustic sessions, and audience song-request broadcasts.",
                memberId = "member_creator_03",
                avatarKey = "live",
                bannerKey = "live",
                websiteUrl = "https://harborlive.example.org",
                socialLinks = listOf("https://social.example.org/harborlive"),
                createdAt = now - 20 * day,
                updatedAt = now - hour
            )
        )

        val mediaItems = listOf(
            MediaItem(
                id = "med_01",
                title = "Lighting a Night Set on a Small Crew",
                description = "How we shaped soft key lights and practical tungsten lamps in a cramped studio warehouse without losing shadow contrast.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                thumbnailKey = "documentary",
                contentType = "video",
                contentRating = "TV-G",
                category = "Filmmaking",
                tags = listOf("lighting", "cinematography", "indie"),
                language = "en",
                durationSeconds = 764,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_01",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_studio_north",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "published",
                submittedAt = now - 10 * day,
                publishedAt = now - 8 * day
            ),
            MediaItem(
                id = "med_02",
                title = "Quiet Rooms: Recording Clean Dialogue",
                description = "An audio guide covering acoustic panel placement, boom mic angles, and room tone habits for crisp home studios.",
                mediaUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                thumbnailKey = "audio",
                contentType = "audio",
                contentRating = "TV-Y7",
                category = "Audio Craft",
                tags = listOf("podcast", "microphone", "acoustics"),
                language = "en",
                durationSeconds = 1120,
                rightsVerified = true,
                rightsValidUntil = now + 180 * day,
                rightsRecordId = "rr_02",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_signal_press",
                creatorMemberId = "member_creator_02",
                status = "published",
                submittedAt = now - 9 * day,
                publishedAt = now - 6 * day
            ),
            MediaItem(
                id = "med_03",
                title = "Late Desk Live — Mixing & Song Requests",
                description = "Live studio desk session covering vocal EQ, live stream loudness targets, and viewer-requested NoiseGround tracks.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                thumbnailKey = "live",
                contentType = "livestream",
                contentRating = "TV-PG",
                category = "Live",
                tags = listOf("live", "mixing", "music"),
                language = "en",
                durationSeconds = 0,
                rightsVerified = true,
                rightsValidUntil = now + 90 * day,
                rightsRecordId = "rr_03",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_harbor_live",
                creatorMemberId = "member_creator_03",
                status = "published",
                submittedAt = now - 2 * day,
                publishedAt = now - 2 * hour
            ),
            MediaItem(
                id = "med_04",
                title = "Color Grading Basics for Documentary Shorts",
                description = "Balancing skin tones, highlights, and subtle teal shadows inside a calm node pipeline designed for fast turnarounds.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                thumbnailKey = "documentary",
                contentType = "video",
                contentRating = "TV-PG",
                category = "Post-Production",
                tags = listOf("color", "grading", "editing"),
                language = "en",
                durationSeconds = 945,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_04",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_studio_north",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "published",
                submittedAt = now - 6 * day,
                publishedAt = now - 4 * day
            ),
            MediaItem(
                id = "med_05",
                title = "Field Notes: Dawn Soundscapes of the Coast",
                description = "Binaural coastal recordings paired with calm production notes about wind protection and stereo field depth.",
                mediaUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                thumbnailKey = "audio",
                contentType = "audio",
                contentRating = "TV-G",
                category = "Documentary",
                tags = listOf("field-recording", "nature", "sound"),
                language = "en",
                durationSeconds = 1580,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_05",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_signal_press",
                creatorMemberId = "member_creator_02",
                status = "published",
                submittedAt = now - 5 * day,
                publishedAt = now - 3 * day
            ),
            MediaItem(
                id = "med_06",
                title = "Independent Broadcast Architecture Walkthrough",
                description = "An inside look at RTMPS ingest, HLS segment delivery, and preparing reliable creator broadcast desks.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
                thumbnailKey = "live",
                contentType = "video",
                contentRating = "TV-14",
                category = "Technology",
                tags = listOf("streaming", "rtmps", "hls"),
                language = "en",
                durationSeconds = 612,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_06",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_harbor_live",
                creatorMemberId = "member_creator_03",
                status = "published",
                submittedAt = now - 4 * day,
                publishedAt = now - day
            ),
            // Pending submission for Creator Studio & Site Moderation workflows
            MediaItem(
                id = "med_pending_01",
                title = "Building Portable LED Softboxes",
                description = "DIY diffusion frames and battery rig notes for mobile interviews.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
                thumbnailKey = "documentary",
                contentType = "video",
                contentRating = "TV-G",
                category = "Filmmaking",
                tags = listOf("gear", "lighting", "diy"),
                language = "en",
                durationSeconds = 488,
                rightsVerified = false,
                rightsValidUntil = null,
                rightsRecordId = "rr_pending_01",
                rightsTerritories = emptyList(),
                creatorChannelId = "ch_studio_north",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "pending_review",
                submittedAt = now - 6 * hour
            )
        )

        val rightsRecords = listOf(
            RightsRecord("rr_01", "med_01", SessionRole.CREATOR.memberId!!, "original_work", "Studio North", "Original studio production filmed in-house.", listOf("WORLDWIDE"), now - 10 * day, null, "https://studionorth.example.org/rights/med01", "verified", now - 10 * day, now - 8 * day, SessionRole.SITE_OWNER.memberId!!, "Verified worldwide rights."),
            RightsRecord("rr_02", "med_02", "member_creator_02", "original_work", "Signal Press Audio", "Original podcast recording and mix.", listOf("WORLDWIDE"), now - 9 * day, now + 180 * day, "", "verified", now - 9 * day, now - 6 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_03", "med_03", "member_creator_03", "licensed", "Harbor Desk Live", "Live broadcast cleared for worldwide streaming.", listOf("WORLDWIDE"), now - 2 * day, now + 90 * day, "", "verified", now - 2 * day, now - 2 * hour, SessionRole.SITE_OWNER.memberId!!, "Approved for live broadcast."),
            RightsRecord("rr_04", "med_04", SessionRole.CREATOR.memberId!!, "original_work", "Studio North", "Original grading tutorial footage.", listOf("WORLDWIDE"), now - 6 * day, null, "", "verified", now - 6 * day, now - 4 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_05", "med_05", "member_creator_02", "original_work", "Signal Press Audio", "Field recordings captured by Signal Press crew.", listOf("WORLDWIDE"), now - 5 * day, null, "", "verified", now - 5 * day, now - 3 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_06", "med_06", "member_creator_03", "commissioned", "Harbor Desk Live", "Commissioned walkthrough with worldwide clearance.", listOf("WORLDWIDE"), now - 4 * day, null, "", "verified", now - 4 * day, now - day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_pending_01", "med_pending_01", SessionRole.CREATOR.memberId!!, "original_work", "Studio North", "Original workshop footage awaiting owner review.", listOf("WORLDWIDE"), now - 6 * hour, null, "", "pending_review", now - 6 * hour)
        )

        val liveStreams = listOf(
            LiveStream(
                id = "live_01",
                streamPath = "harbor-desk-9f3a2c",
                streamKeyHash = "sha256_redacted_harbor_01",
                creatorChannelId = "ch_harbor_live",
                creatorMemberId = "member_creator_03",
                mediaItemId = "med_03",
                status = "live",
                protocol = "RTMPS",
                ingestUrl = "rtmps://ingest.myoutlet.example/live/harbor-desk-9f3a2c",
                createdAt = now - 3 * hour,
                startedAt = now - 2 * hour,
                updatedAt = now - hour,
                songRequestsEnabled = true,
                songRequestPriceMinor = 250L,
                songRequestCurrency = "USD",
                songRequestPaymentInstructions = "Send payment using any accepted creator method and enter your transaction reference below. The creator verifies receipt outside MyOutlet before adding songs to the queue."
            )
        )

        val chatMessages = listOf(
            LiveChatMessage("chat_01", "live_01", "med_03", "ch_harbor_live", "member_creator_03", "Harbor Desk Live", "Welcome to the late desk stream! Drop mixing questions or pick a track from NoiseGround.", "published", now - 45 * 60_000L),
            LiveChatMessage("chat_02", "live_01", "med_03", "ch_harbor_live", "member_viewer_01", "Alex Rivera", "That vocal compressor ratio sounds so warm tonight.", "published", now - 18 * 60_000L),
            LiveChatMessage("chat_03", "live_01", "med_03", "ch_harbor_live", "member_creator_02", "Signal Press Audio", "Just tuned in from the booth — great stereo image!", "published", now - 8 * 60_000L)
        )

        val noiseGroundTracks = listOf(
            NoiseGroundTrack("ng_01", "Harbor Lights (Acoustic)", "Maya Lin", "Calm acoustic guitar & brush snare instrumental.", "Acoustic"),
            NoiseGroundTrack("ng_02", "Midnight Dial", "Glassworks Trio", "Warm Rhodes keys with subtle vinyl crackle.", "Lo-Fi"),
            NoiseGroundTrack("ng_03", "Paper Lanterns", "Soren Halvorsen", "Ambient synth pad recorded in one take.", "Ambient"),
            NoiseGroundTrack("ng_04", "Rain on Pine", "Tessa Okafor", "Fingerpicked folk ballad for late broadcasts.", "Folk"),
            NoiseGroundTrack("ng_05", "Copper Wire", "The Relay Band", "Upbeat indie groove with clean guitar riffs.", "Indie"),
            NoiseGroundTrack("ng_06", "Quiet Transit", "Kei Takahashi", "Minimalist electric piano and muted bass.", "Jazz"),
            NoiseGroundTrack("ng_07", "Northern Drift", "Alba Soler", "Atmospheric cello and soft analog percussion.", "Instrumental")
        )

        val songPayments = listOf(
            SongRequestPayment(
                id = "srp_01",
                liveStreamId = "live_01",
                creatorChannelId = "ch_harbor_live",
                requesterMemberId = "member_viewer_01",
                requesterName = "Alex Rivera",
                amountMinor = 250L,
                currency = "USD",
                paymentMethod = "Direct transfer",
                paymentReference = "TXN-HARBOR-4821",
                requestIds = listOf("sr_01"),
                status = "confirmed",
                createdAt = now - 35 * 60_000L,
                reviewedByMemberId = "member_creator_03",
                reviewedAt = now - 30 * 60_000L,
                reviewNote = "Confirmed receipt."
            )
        )

        val songRequests = listOf(
            SongRequest(
                id = "sr_01",
                title = "Harbor Lights (Acoustic)",
                artist = "Maya Lin",
                creatorChannelId = "ch_harbor_live",
                liveStreamId = "live_01",
                requesterMemberId = "member_viewer_01",
                sourceService = "NoiseGround",
                sourceTrackId = "ng_01",
                paymentBatchId = "srp_01",
                paymentAmountMinor = 250L,
                paymentCurrency = "USD",
                status = "queued",
                createdAt = now - 35 * 60_000L
            )
        )

        val comments = listOf(
            MediaComment("cmt_01", "med_01", "member_viewer_01", "Alex Rivera", "The overhead bounce trick saved our shoot last weekend. Clear breakdown!", "published", now - 3 * day, now - 3 * day),
            MediaComment("cmt_02", "med_02", "member_creator_01", "Studio North", "Room tone reminders are underrated — great episode.", "published", now - 2 * day, now - 2 * day),
            MediaComment("cmt_pending_01", "med_01", "member_viewer_02", "Jordan Cole", "Edited comment: could you share the diffuser cloth brand you mentioned at 4:20?", "pending_review", now - 5 * hour, now - 2 * hour)
        )

        val likes = listOf(
            MediaLike("med_01:member_viewer_01", "med_01", "member_viewer_01", now - 3 * day),
            MediaLike("med_01:member_creator_02", "med_01", "member_creator_02", now - 2 * day),
            MediaLike("med_02:member_creator_01", "med_02", "member_creator_01", now - 2 * day),
            MediaLike("med_03:member_viewer_01", "med_03", "member_viewer_01", now - hour)
        )

        val metrics = listOf(
            MediaMetric("med_01", "ch_studio_north", 142, 48200, 89, now - hour),
            MediaMetric("med_04", "ch_studio_north", 96, 36400, 58, now - 3 * hour),
            MediaMetric("med_02", "ch_signal_press", 204, 84100, 128, now - 2 * hour),
            MediaMetric("med_05", "ch_signal_press", 118, 61200, 72, now - 5 * hour),
            MediaMetric("med_03", "ch_harbor_live", 76, 22900, 19, now - 15 * 60_000L)
        )

        val playlists = listOf(
            MediaPlaylist(
                id = "pl_01",
                creatorChannelId = "ch_studio_north",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                title = "Production Essentials",
                description = "Lighting, audio capture, and color grading walkthroughs.",
                visibility = "public",
                createdAt = now - 7 * day,
                updatedAt = now - day
            )
        )

        val playlistItems = listOf(
            PlaylistItem("pl_01", "med_01", "pl_01:med_01", 0, now - 7 * day),
            PlaylistItem("pl_01", "med_02", "pl_01:med_02", 1, now - 5 * day),
            PlaylistItem("pl_01", "med_04", "pl_01:med_04", 2, now - 2 * day)
        )

        val follows = listOf(
            CreatorFollow(SessionRole.CREATOR.memberId!!, "ch_signal_press", now - 6 * day),
            CreatorFollow(SessionRole.MEMBER.memberId!!, "ch_studio_north", now - 8 * day),
            CreatorFollow(SessionRole.MEMBER.memberId!!, "ch_harbor_live", now - 2 * day)
        )

        val progress = listOf(
            PlaybackProgress(SessionRole.CREATOR.memberId!!, "med_02", 340, 1120, false, now - 4 * hour, 340),
            PlaybackProgress(SessionRole.MEMBER.memberId!!, "med_01", 215, 764, false, now - 2 * hour, 215)
        )

        val watchlist = listOf(
            WatchlistEntry(SessionRole.CREATOR.memberId!!, "med_05", now - day),
            WatchlistEntry(SessionRole.MEMBER.memberId!!, "med_04", now - day)
        )

        val notifications = listOf(
            NotificationItem(
                id = "notif_01",
                notificationKey = "follow:ch_studio_north:member_viewer_01",
                recipientMemberId = SessionRole.CREATOR.memberId!!,
                actorMemberId = "member_viewer_01",
                type = "new_follower",
                creatorChannelId = "ch_studio_north",
                sourceId = "follow_seed_01",
                message = "Alex Rivera followed Studio North.",
                createdAt = now - 8 * day
            ),
            NotificationItem(
                id = "notif_02",
                notificationKey = "comment:med_01:cmt_01",
                recipientMemberId = SessionRole.CREATOR.memberId!!,
                actorMemberId = "member_viewer_01",
                type = "new_comment",
                mediaItemId = "med_01",
                creatorChannelId = "ch_studio_north",
                sourceId = "cmt_01",
                message = "New comment on \"Lighting a Night Set on a Small Crew\".",
                createdAt = now - 3 * day
            ),
            NotificationItem(
                id = "notif_03",
                notificationKey = "live:live_01:${SessionRole.MEMBER.memberId}",
                recipientMemberId = SessionRole.MEMBER.memberId!!,
                actorMemberId = "member_creator_03",
                type = "new_live_stream",
                mediaItemId = "med_03",
                creatorChannelId = "ch_harbor_live",
                sourceId = "live_01",
                message = "Harbor Desk Live is now live: Late Desk Live — Mixing & Song Requests.",
                createdAt = now - 2 * hour
            )
        )

        val uploads = listOf(
            MediaUploadSession(
                id = "upl_01",
                ownerMemberId = SessionRole.CREATOR.memberId!!,
                fileName = "led_softboxes_master.mp4",
                mimeType = "video/mp4",
                mediaType = "video",
                status = "submitted",
                fileUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
                sizeInBytes = 42_850_000L,
                createdAt = now - 7 * hour,
                uploadedAt = now - 6 * hour,
                readyAt = now - 6 * hour,
                mediaItemId = "med_pending_01"
            )
        )

        return AppDatabaseState(
            activeRole = SessionRole.CREATOR,
            mediaItems = mediaItems,
            uploadSessions = uploads,
            viewerPreferences = listOf(
                ViewerPreference(SessionRole.CREATOR.memberId!!, "TV-MA", false, now),
                ViewerPreference(SessionRole.MEMBER.memberId!!, "TV-PG", false, now),
                ViewerPreference(SessionRole.SITE_OWNER.memberId!!, "TV-MA", false, now)
            ),
            contentReports = emptyList(),
            rightsRecords = rightsRecords,
            liveStreams = liveStreams,
            liveChatMessages = chatMessages,
            liveChatReports = emptyList(),
            liveChatBans = emptyList(),
            creatorChannels = channels,
            songRequests = songRequests,
            songRequestPayments = songPayments,
            watchlist = watchlist,
            notifications = notifications,
            playlists = playlists,
            playlistItems = playlistItems,
            mediaLikes = likes,
            mediaComments = comments,
            mediaMetrics = metrics,
            creatorFollows = follows,
            playbackProgress = progress,
            noiseGroundTracks = noiseGroundTracks
        )
    }
}
