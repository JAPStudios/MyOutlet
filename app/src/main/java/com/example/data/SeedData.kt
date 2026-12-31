package com.example.data

object SeedData {
    const val CURRENT_VERSION = 2

    fun initial(): AppDatabaseState {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 86_400_000L

        val channels = listOf(
            CreatorChannel(
                id = "ch_japstudios",
                name = "JAPStudios",
                handle = "japbstudios",
                description = "Jelly & Peanut Productions — PB&J, O.M.G., Tales of Grimwald, The Shakespearience, and MyOutlet originals.",
                memberId = SessionRole.CREATOR.memberId!!,
                avatarKey = "documentary",
                bannerKey = "hero",
                websiteUrl = "https://japbstudios.wixsite.com/myoutlet",
                socialLinks = listOf("https://youtube.com/@japbstudios"),
                createdAt = now - 60 * day,
                updatedAt = now - hour
            ),
            CreatorChannel(
                id = "ch_creespyracies",
                name = "Creespyracies",
                handle = "creespiracies",
                description = "Minvida and Ursa Birch investigate ancient paranormal mysteries from Beach Falls, Oregomarva, NY in the year 3000.",
                memberId = "member_creator_02",
                avatarKey = "live",
                bannerKey = "live",
                websiteUrl = "https://youtube.com/@creespiracies",
                createdAt = now - 45 * day,
                updatedAt = now - 3 * hour
            ),
            CreatorChannel(
                id = "ch_jenny_potter",
                name = "Jenny Potter",
                handle = "jennypotter2602",
                description = "Creator updates, community streams, and behind-the-scenes work on MyOutlet.",
                memberId = "member_creator_03",
                avatarKey = "audio",
                bannerKey = "audio",
                websiteUrl = "https://youtube.com/@jennypotter2602",
                createdAt = now - 40 * day,
                updatedAt = now - 2 * hour
            ),
            CreatorChannel("ch_amber_potter", "Amber Potter", "amberpotter1439", "Partner creator on MyOutlet.", "member_p01", "audio", "hero"),
            CreatorChannel("ch_crystal", "Crystal _421_10", "crystal__-cu8pd", "Partner creator on MyOutlet.", "member_p02", "documentary", "hero"),
            CreatorChannel("ch_fandoms", "Fandoms & Community", "fandomations", "Community showcases and fandom discussions.", "member_p03", "live", "live"),
            CreatorChannel("ch_club_elemental", "Club Elemental", "clubelementalsmp", "Collaborative gaming and storytelling.", "member_p04", "live", "live"),
            CreatorChannel("ch_channel_zero", "Channel Zero", "chann3lz3r0", "Late-night broadcasts and audio-visual projects.", "member_p05", "audio", "audio"),
            CreatorChannel("ch_marisa", "Marisa Caruso", "mrsacrso", "Partner creator on MyOutlet.", "member_p06", "documentary", "hero"),
            CreatorChannel("ch_raven", "Raven Emissary Corps", "mr.bluemoon2343", "Partner creator on MyOutlet.", "member_p07", "live", "live"),
            CreatorChannel("ch_keeria", "Keeria Lambert", "keerialambert484", "Partner creator on MyOutlet.", "member_p08", "audio", "audio"),
            CreatorChannel("ch_prattsville_res", "Prattsville Art Center & Residency", "prattsvilleart2686", "Artists in residence, workshops, and performances.", "member_p09", "documentary", "hero"),
            CreatorChannel("ch_prattsville_com", "Prattsville Art & Community", "prattsvilleartcenter", "Local arts programming and community events.", "member_p10", "documentary", "hero"),
            CreatorChannel("ch_cmpe", "CMP&E", "cnpepacr", "Partner creator on MyOutlet.", "member_p11", "audio", "audio"),
            CreatorChannel("ch_dubtrooper669", "DubTrooper669", "dubtrooper6697", "Partner creator on MyOutlet.", "member_p12", "live", "live"),
            CreatorChannel("ch_dubtrooper", "DubTrooper", "dubtrooper669", "Partner creator on MyOutlet.", "member_p13", "live", "live"),
            CreatorChannel("ch_annoyed_lamb", "Annoyed Lamb", "annoyedlamb666", "Partner creator on MyOutlet.", "member_p14", "documentary", "hero")
        )

        val mediaItems = listOf(
            MediaItem(
                id = "med_01",
                title = "PB&J — Quest for the Lost Compass (Pilot Preview)",
                description = "Three kids set out on a mysterious quest in Jelly & Peanut Productions' original adventure series.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                thumbnailKey = "documentary",
                contentType = "video",
                contentRating = "TV-G",
                category = "Animation",
                tags = listOf("pb&j", "adventure", "jelly-and-peanut"),
                language = "en",
                durationSeconds = 764,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_01",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_japstudios",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "published",
                submittedAt = now - 8 * day,
                publishedAt = now - 2 * hour
            ),
            MediaItem(
                id = "med_02",
                title = "Creespyracies: Beach Falls Archive — Case 01",
                description = "Minvida and Ursa Birch document paranormal history from Beach Falls, Oregomarva in the year 3000 with their pyramid companion.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                thumbnailKey = "live",
                contentType = "video",
                contentRating = "TV-14",
                category = "Mystery",
                tags = listOf("creespyracies", "analogue", "mystery"),
                language = "en",
                durationSeconds = 945,
                rightsVerified = true,
                rightsValidUntil = now + 180 * day,
                rightsRecordId = "rr_02",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_creespyracies",
                creatorMemberId = "member_creator_02",
                status = "published",
                submittedAt = now - 7 * day,
                publishedAt = now - 5 * hour
            ),
            MediaItem(
                id = "med_03",
                title = "AstralSync Live — Broadcast & SilentGround Requests",
                description = "Daily live stream with creator Q&A and audience SilentGround song requests queued in order.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                thumbnailKey = "live",
                contentType = "livestream",
                contentRating = "TV-G",
                category = "Live",
                tags = listOf("live", "astralsync", "silentground"),
                language = "en",
                durationSeconds = 0,
                rightsVerified = true,
                rightsValidUntil = now + 90 * day,
                rightsRecordId = "rr_03",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_jenny_potter",
                creatorMemberId = "member_creator_03",
                status = "published",
                submittedAt = now - 2 * day,
                publishedAt = now - hour
            ),
            MediaItem(
                id = "med_04",
                title = "O.M.G. — Oh My Gawd! (Dog Detective Storyboard)",
                description = "Early look at the anthropomorphic dog detective whose catchphrase is \"Oh. My. God.\" — plus the bonus \"Oh. My. Dog.\" episode.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
                thumbnailKey = "documentary",
                contentType = "video",
                contentRating = "TV-PG",
                category = "Animation",
                tags = listOf("omg", "comedy", "storyboard"),
                language = "en",
                durationSeconds = 612,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_04",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_japstudios",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "published",
                submittedAt = now - 6 * day,
                publishedAt = now - day
            ),
            MediaItem(
                id = "med_05",
                title = "Tales of Grimwald — Soundtrack & WaveWeaver Reading",
                description = "Audio reading and mood score from the original WaveWeaver story adapted by Jelly & Peanut Productions.",
                mediaUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                thumbnailKey = "audio",
                contentType = "audio",
                contentRating = "TV-PG",
                category = "Audio",
                tags = listOf("grimwald", "waveweaver", "soundtrack"),
                language = "en",
                durationSeconds = 1120,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_05",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_japstudios",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "published",
                submittedAt = now - 5 * day,
                publishedAt = now - 2 * day
            ),
            MediaItem(
                id = "med_06",
                title = "The Shakespearience — Milkshake Parlour Session",
                description = "Reimagining Shakespeare's greatest work live at a milkshake parlour with Prattsville arts collaborators.",
                mediaUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                thumbnailKey = "audio",
                contentType = "audio",
                contentRating = "TV-G",
                category = "Performance",
                tags = listOf("shakespearience", "theatre", "live"),
                language = "en",
                durationSeconds = 1580,
                rightsVerified = true,
                rightsValidUntil = null,
                rightsRecordId = "rr_06",
                rightsTerritories = listOf("WORLDWIDE"),
                creatorChannelId = "ch_prattsville_res",
                creatorMemberId = "member_p09",
                status = "published",
                submittedAt = now - 4 * day,
                publishedAt = now - 3 * day
            ),
            MediaItem(
                id = "med_pending_01",
                title = "Saturday Edit — MyOutlet Behind the Scenes",
                description = "Weekly Saturday 12:00 edited update awaiting rights review.",
                mediaUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
                thumbnailKey = "documentary",
                contentType = "video",
                contentRating = "TV-G",
                category = "Animation",
                tags = listOf("saturday", "bts"),
                language = "en",
                durationSeconds = 488,
                rightsVerified = false,
                rightsValidUntil = null,
                rightsRecordId = "rr_pending_01",
                rightsTerritories = emptyList(),
                creatorChannelId = "ch_japstudios",
                creatorMemberId = SessionRole.CREATOR.memberId!!,
                status = "pending_review",
                submittedAt = now - 6 * hour
            )
        )

        val rightsRecords = listOf(
            RightsRecord("rr_01", "med_01", SessionRole.CREATOR.memberId!!, "original_work", "Jelly & Peanut Productions", "Original PB&J series production.", listOf("WORLDWIDE"), now - 8 * day, null, "https://japbstudios.wixsite.com/myoutlet", "verified", now - 8 * day, now - 7 * day, SessionRole.SITE_OWNER.memberId!!, "Verified worldwide rights."),
            RightsRecord("rr_02", "med_02", "member_creator_02", "original_work", "Creespyracies", "Original mixed-media series.", listOf("WORLDWIDE"), now - 7 * day, now + 180 * day, "", "verified", now - 7 * day, now - 6 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_03", "med_03", "member_creator_03", "original_work", "Jenny Potter", "Approved AstralSync live broadcast.", listOf("WORLDWIDE"), now - 2 * day, now + 90 * day, "", "verified", now - 2 * day, now - hour, SessionRole.SITE_OWNER.memberId!!, "Approved for live."),
            RightsRecord("rr_04", "med_04", SessionRole.CREATOR.memberId!!, "original_work", "Jelly & Peanut Productions", "Original O.M.G. storyboard.", listOf("WORLDWIDE"), now - 6 * day, null, "", "verified", now - 6 * day, now - 5 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_05", "med_05", SessionRole.CREATOR.memberId!!, "original_work", "Jelly & Peanut Productions", "Original WaveWeaver story adaptation.", listOf("WORLDWIDE"), now - 5 * day, null, "", "verified", now - 5 * day, now - 4 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_06", "med_06", "member_p09", "commissioned", "Prattsville Art Center & Residency", "Live parlour session cleared worldwide.", listOf("WORLDWIDE"), now - 4 * day, null, "", "verified", now - 4 * day, now - 3 * day, SessionRole.SITE_OWNER.memberId!!, "Verified."),
            RightsRecord("rr_pending_01", "med_pending_01", SessionRole.CREATOR.memberId!!, "original_work", "Jelly & Peanut Productions", "Awaiting owner review.", listOf("WORLDWIDE"), now - 6 * hour, null, "", "pending_review", now - 6 * hour)
        )

        val liveStreams = listOf(
            LiveStream(
                id = "live_01",
                streamPath = "astralsync-live-01",
                streamKeyHash = "sha256_redacted_astralsync_01",
                creatorChannelId = "ch_jenny_potter",
                creatorMemberId = "member_creator_03",
                mediaItemId = "med_03",
                status = "live",
                protocol = "RTMPS",
                ingestUrl = "rtmps://mediamtx-production-61fdcd13.up.railway.app/live/astralsync-live-01",
                createdAt = now - 2 * hour,
                startedAt = now - hour,
                updatedAt = now - hour,
                songRequestsEnabled = true,
                songRequestPriceMinor = 200L,
                songRequestCurrency = "USD",
                songRequestPaymentInstructions = "Viewers may use any accepted payment method (Butter Bank encouraged for lower costs) and enter the transaction reference below."
            )
        )

        val chatMessages = listOf(
            LiveChatMessage("chat_01", "live_01", "med_03", "ch_jenny_potter", "member_creator_03", "Jenny Potter", "Welcome to AstralSync live! Request tracks from SilentGround anytime.", "published", now - 40 * 60_000L),
            LiveChatMessage("chat_02", "live_01", "med_03", "ch_jenny_potter", SessionRole.CREATOR.memberId!!, "JAPStudios", "Daily Shorts drop at 16:00 and edited videos Saturdays at 12:00!", "published", now - 15 * 60_000L),
            LiveChatMessage("chat_03", "live_01", "med_03", "ch_jenny_potter", "member_creator_02", "Creespyracies", "Beach Falls Archive Case 02 edit is almost ready.", "published", now - 6 * 60_000L)
        )

        val silentGroundTracks = listOf(
            NoiseGroundTrack("sg_01", "Beach Falls Theme", "Creespyracies", "Atmospheric analogue synth score.", "Mystery"),
            NoiseGroundTrack("sg_02", "Milkshake Parlour Rag", "The Shakespearience", "Playful upright piano & brass.", "Performance"),
            NoiseGroundTrack("sg_03", "Grimwald Woods", "Jelly & Peanut Productions", "Whimsical mystery instrumental.", "Animation"),
            NoiseGroundTrack("sg_04", "Oh My Gawd! (Main Riff)", "JAPStudios", "Noir bassline detective cue.", "Comedy"),
            NoiseGroundTrack("sg_05", "AstralSync Midnight", "Channel Zero", "Chill late-night ambient loop.", "Ambient"),
            NoiseGroundTrack("sg_06", "PB&J Road Trip", "JAPStudios", "Upbeat acoustic guitar quest cue.", "Acoustic")
        )

        val songPayments = listOf(
            SongRequestPayment(
                id = "srp_01",
                liveStreamId = "live_01",
                creatorChannelId = "ch_jenny_potter",
                requesterMemberId = "member_viewer_01",
                requesterName = "Alex Rivera",
                amountMinor = 200L,
                currency = "USD",
                paymentMethod = "Butter Bank",
                paymentReference = "BB-AST-4821",
                requestIds = listOf("sr_01"),
                status = "confirmed",
                createdAt = now - 30 * 60_000L,
                reviewedByMemberId = "member_creator_03",
                reviewedAt = now - 25 * 60_000L,
                reviewNote = "Confirmed."
            )
        )

        val songRequests = listOf(
            SongRequest("sr_01", "Beach Falls Theme", "Creespyracies", "ch_jenny_potter", "live_01", "member_viewer_01", "SilentGround", "sg_01", "srp_01", 200L, "USD", "queued", now - 30 * 60_000L)
        )

        val comments = listOf(
            MediaComment("cmt_01", "med_01", "member_viewer_01", "Alex Rivera", "Can't wait for the full PB&J episode!", "published", now - 90 * 60_000L, now - 90 * 60_000L),
            MediaComment("cmt_02", "med_02", SessionRole.CREATOR.memberId!!, "JAPStudios", "The pyramid companion steals every scene.", "published", now - 4 * hour, now - 4 * hour),
            MediaComment("cmt_pending_01", "med_01", "member_viewer_02", "Jordan Cole", "Edited comment: is the Saturday 12:00 edit airing on AstralSync too?", "pending_review", now - 3 * hour, now - hour)
        )

        val likes = listOf(
            MediaLike("med_01:member_viewer_01", "med_01", "member_viewer_01", now - day),
            MediaLike("med_01:member_creator_02", "med_01", "member_creator_02", now - hour),
            MediaLike("med_02:member_creator_01", "med_02", "member_creator_01", now - hour),
            MediaLike("med_03:member_viewer_01", "med_03", "member_viewer_01", now - 20 * 60_000L)
        )

        val metrics = listOf(
            MediaMetric("med_01", "ch_japstudios", 412, 128000, 290, now - hour),
            MediaMetric("med_02", "ch_creespyracies", 638, 194000, 412, now - 2 * hour),
            MediaMetric("med_03", "ch_jenny_potter", 184, 54000, 62, now - 15 * 60_000L),
            MediaMetric("med_04", "ch_japstudios", 295, 81000, 178, now - 3 * hour),
            MediaMetric("med_05", "ch_japstudios", 176, 62000, 110, now - 4 * hour),
            MediaMetric("med_06", "ch_prattsville_res", 248, 93000, 152, now - 5 * hour)
        )

        val playlists = listOf(
            MediaPlaylist("pl_01", "ch_japstudios", SessionRole.CREATOR.memberId!!, "Jelly & Peanut Originals", "PB&J, O.M.G., Tales of Grimwald, and The Shakespearience.", "public", now - 7 * day, now - day)
        )

        val playlistItems = listOf(
            PlaylistItem("pl_01", "med_01", "pl_01:med_01", 0, now - 7 * day),
            PlaylistItem("pl_01", "med_04", "pl_01:med_04", 1, now - 5 * day),
            PlaylistItem("pl_01", "med_05", "pl_01:med_05", 2, now - 2 * day)
        )

        val follows = listOf(
            CreatorFollow(SessionRole.CREATOR.memberId!!, "ch_creespyracies", now - 6 * day),
            CreatorFollow(SessionRole.CREATOR.memberId!!, "ch_jenny_potter", now - 5 * day),
            CreatorFollow(SessionRole.CREATOR.memberId!!, "ch_prattsville_res", now - 4 * day),
            CreatorFollow(SessionRole.MEMBER.memberId!!, "ch_japstudios", now - 8 * day),
            CreatorFollow(SessionRole.MEMBER.memberId!!, "ch_creespyracies", now - 2 * day)
        )

        val progress = listOf(
            PlaybackProgress(SessionRole.CREATOR.memberId!!, "med_02", 340, 945, false, now - 2 * hour, 340),
            PlaybackProgress(SessionRole.MEMBER.memberId!!, "med_01", 215, 764, false, now - hour, 215)
        )

        val watchlist = listOf(
            WatchlistEntry(SessionRole.CREATOR.memberId!!, "med_06", now - day),
            WatchlistEntry(SessionRole.MEMBER.memberId!!, "med_04", now - day)
        )

        val notifications = listOf(
            NotificationItem("notif_01", "follow:ch_japstudios:member_viewer_01", SessionRole.CREATOR.memberId!!, "member_viewer_01", "new_follower", creatorChannelId = "ch_japstudios", sourceId = "follow_seed_01", message = "Alex Rivera subscribed to JAPStudios.", createdAt = now - 8 * day),
            NotificationItem("notif_02", "comment:med_01:cmt_01", SessionRole.CREATOR.memberId!!, "member_viewer_01", "new_comment", mediaItemId = "med_01", creatorChannelId = "ch_japstudios", sourceId = "cmt_01", message = "New comment on \"PB&J — Quest for the Lost Compass\".", createdAt = now - 90 * 60_000L),
            NotificationItem("notif_03", "live:live_01:${SessionRole.CREATOR.memberId}", SessionRole.CREATOR.memberId!!, "member_creator_03", "new_live_stream", mediaItemId = "med_03", creatorChannelId = "ch_jenny_potter", sourceId = "live_01", message = "Jenny Potter is live: AstralSync Live — Broadcast & SilentGround Requests.", createdAt = now - hour)
        )

        val uploads = listOf(
            MediaUploadSession("upl_01", SessionRole.CREATOR.memberId!!, "saturday_edit_master.mp4", "video/mp4", "video", "submitted", "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4", 42_850_000L, now - 7 * hour, now - 6 * hour, now - 6 * hour, "med_pending_01")
        )

        return AppDatabaseState(
            seedVersion = CURRENT_VERSION,
            activeRole = SessionRole.CREATOR,
            mediaItems = mediaItems,
            uploadSessions = uploads,
            viewerPreferences = listOf(
                ViewerPreference(SessionRole.CREATOR.memberId!!, "TV-MA", false, now),
                ViewerPreference(SessionRole.MEMBER.memberId!!, "TV-PG", false, now),
                ViewerPreference(SessionRole.SITE_OWNER.memberId!!, "TV-MA", false, now)
            ),
            rightsRecords = rightsRecords,
            liveStreams = liveStreams,
            liveChatMessages = chatMessages,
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
            noiseGroundTracks = silentGroundTracks
        )
    }
}
