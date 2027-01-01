package com.example.data

object SeedData {
    const val CURRENT_VERSION = 4

    /**
     * Clean initial state with zero placeholder or fabricated catalog entries.
     * Channels, media, playlists, live streams, and song requests are created by the user.
     */
    fun initial(): AppDatabaseState = AppDatabaseState(
        seedVersion = CURRENT_VERSION,
        activeRole = SessionRole.CREATOR
    )
}
