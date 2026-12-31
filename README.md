# MyOutlet (Android)

Audiovisual publishing, live streaming, and creator channels platform built with **Kotlin**, **Jetpack Compose**, and **Material 3**. Rewritten from the imported `JAPStudios/MyOutlet` repository.

## Features

- **Discover**: Hero banner, search across titles/descriptions/categories/tags, format filters (All / Video / Audio), content-rating preference selector (`TV-Y` through `TV-MA` + `Unrated` toggle), rights-verified published catalog grid, pagination, and FAQ view.
- **Media Player & Engagement**: Real **Media3 ExoPlayer** video/audio/HLS playback with resume position tracking, likes, watchlist saving, playlist management, comments with edit/delete (edits return to pending review), and content reporting.
- **Live Broadcasts & Chat**: Active verified live streams, real-time live chat (500-char limit, control-char filtering, 5 messages / 10 seconds rate limit, report message, channel-owner message removal & member timeout/ban controls), and **NoiseGround** song requests with ordered queue, dynamic minor-unit pricing, and external payment-reference confirmation workflow.
- **Creators**: Creator channel directory, search, full channel profile view with banner/avatar/links, follow/unfollow, and filtered published media.
- **Library**: Continue watching progress bar, watchlist, following channels & feed, public/unlisted/private playlists with item reordering, and unread notifications feed.
- **Creator Studio & Site Moderation**: Session role switcher (Guest / Member / Creator / Site owner), channel profile editor, media submission with Android zero-permission Photo Picker (`PickVisualMedia`) for MP4 selection, distribution rights declarations, creator analytics, live broadcast creation/ending, song-request payment batch confirmation, chat restriction management, and site-owner moderation queues for rights, submissions, content reports, live-chat reports, and pending comments.

## Architecture & Persistence

- **UI**: Jetpack Compose + Material 3 (`Space Grotesk` & `Inter` bundled locally in `app/src/main/res/font/`), edge-to-edge layout, adaptive `NavigationBar` / `NavigationRail`, and custom adaptive launcher icon.
- **State**: `MyOutletViewModel` + `StateFlow` with `collectAsStateWithLifecycle`.
- **Storage**: `MyOutletRepository` persists all modeled collections locally to `filesDir/myoutlet_store.json` via `kotlinx.serialization`.
- **Playback & Images**: Media3 ExoPlayer (`media3-exoplayer`, `media3-exoplayer-hls`, `media3-ui`) and Coil 3 (`coil-compose`, `coil-network-okhttp`).

## Build

- Android SDK 36, JDK 21, AGP 9.1.1, Gradle 9.3.1
- Run `./gradlew :app:assembleDebug` to produce `app/build/outputs/apk/debug/app-debug.apk`.

## Notes & Known Limitations

- Backend Wix Velo web modules, MediaMTX RTMPS ingest server, and remote Wix CMS collections are replaced with a persistent local repository and realistic seed data.
- Song-request payments remain reference-only records (no payment processing or banking SDKs are integrated).