<div align="center">

# GlassPulse Audio

### A Minimalist Local Audiophile Music Player for Android

*Crafted with **Liquid Glass** aesthetics, dynamic album-art theming, synchronized lyrics, and zero-distraction offline playback.*

<p>
  <img src="https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%E2%80%9336)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Storage-Room%20%2B%20Offline--First-F97316?style=for-the-badge" alt="Offline-First" />
</p>

<p>
  <a href="#features">Features</a> &bull;
  <a href="#liquid-glass-themes">Themes</a> &bull;
  <a href="#supported-formats">Formats</a> &bull;
  <a href="#architecture--tech-stack">Architecture</a> &bull;
  <a href="#building-locally">Build</a> &bull;
  <a href="#automated-apk-releases">APK Releases</a>
</p>

</div>

---

## Overview

**GlassPulse Audio** is a modern, completely offline Android music player built from the ground up in **Kotlin** and **Jetpack Compose**. Designed for listeners who care about album collections and visual craft, it wraps your local audio library in a translucent **Liquid Glass** interface whose ambient lighting and accents adapt dynamically to whatever album artwork is playing.

No accounts, no cloud lock-in, no ads — just your music, clean audio playback, and smooth motion.

---

## Features

### Visuals & Dynamic Liquid Glass
- **Real-Time Album-Art Theming** — Extracts dominant and accent hues from the active track's artwork to tint the animated ambient mesh background, progress bars, controls, and floating navigation bar.
- **3 Selectable Theme Styles** — Switch effortlessly between **Dynamic Glass**, **OLED Obsidian** (true `#000000` canvas for AMOLED displays), and **Frost Prism**.
- **Vinyl Disc & Glossy Sleeve Modes** — Toggle between a spinning vinyl record presentation and a classic glossy album sleeve, complete with swipe-to-skip and double-tap play/pause gestures.
- **Floating Glass Navigation & Mini Player** — Stacked frosted-glass Now Playing bar and capsule bottom navigation that stay out of your way.

### Now Playing Studio
- **Live Interactive Waveform Visualizer** — Reactive audio bars tinted with dynamic album colors; tap or drag directly on the waveform to scrub.
- **Synchronized Local `.lrc` Lyrics Viewer** — Automatically discovers sidecar `.lrc` files in the track's folder, supports manual editing/pasting, highlights the active line in real time, and lets you tap any line to jump straight to that timestamp.
- **Interactive Up Next Queue** — Add songs with **Play Next** or **Add to Queue**, reorder tracks, shuffle upcoming items, remove individual entries, or clear the remaining queue.
- **Album Listening Progress** — Automatically remembers where you left off in each album so you can resume right where you paused.

### Library Navigation & Organization
- **4-Tab Experience** — **Home** (time-of-day dashboard, *Continue Listening*, *Pinned Albums*, *Recently Added*, one-tap *Shuffle All*), **Albums** (grid with sorting, instant search, multi-disc support, pinned shelf, and artist profiles), **Playlists** (create and curate custom playlists), and **Favorites**.
- **Artist Discography Profiles** — Tap any artist badge to explore all their albums and tracks with Play All and Mix actions.

### Clean Audiophile Playback Engine
- **Smooth Anti-Pop Track Starts** — Brief silent buffer priming with a smooth fade-in ramp eliminates startup pops, clicks, and volume spikes.
- **5-Band DSP Equalizer & Speed Control** — Clean unprocessed bypass by default; when enabled, tune 5 frequency bands (`60Hz` – `14kHz`), acoustic presets, Bass Boost, and 3D Spatial sound with built-in headroom protection to prevent digital clipping. Playback speed (`0.5x` – `2.0x`) works independently at any time.
- **Sleep Timer** — Set a countdown with gentle fade-out or choose *Stop After Current Track*.
- **True Background Playback** — Runs in a dedicated `mediaPlayback` Foreground Service with `MediaSessionCompat`, lock-screen & notification controls (Previous, Play/Pause, Next, Close), headset unplug pause (`ACTION_AUDIO_BECOMING_NOISY`), and audio focus handling.

### Smart Scanner & Library Hygiene
- **Automatic Sync & Deduplication** — Syncs with Android `MediaStore` on launch and app resume, filters out trashed/pending/missing files, prunes deleted tracks automatically, and deduplicates overlapping entries across device storage and folder imports while preserving your Favorites.
- **Folder Manager & Voice Note Exclusion** — Toggle visibility per folder or use one-tap **Exclude Voice Notes & Calls** to hide WhatsApp audio, call recordings, sound recorders, ringtones, and notification folders.
- **SAF Folder & File Import** — Import additional folders or individual audio files anytime via Android's Storage Access Framework.
- **Scoped Storage Safe Deletion** — Permanently delete tracks or albums using Android 11+'s system delete confirmation dialog.

---

## Liquid Glass Themes

| Theme | Look & Feel | Best For |
| :--- | :--- | :--- |
| **Dynamic Glass** | Translucent dark obsidian glass bathed in vibrant animated album-art mesh lighting | Everyday listening & visual immersion |
| **OLED Obsidian** | Pure `#000000` pitch-black background with crisp dynamic rim lighting | AMOLED battery savings & late-night listening |
| **Frost Prism** | Luminous crystal-tinted glass surfaces with rich prism highlights | High-contrast clarity & bright artwork |

---

## Supported Formats

| Format | Extensions | Notes |
| :--- | :--- | :--- |
| **FLAC** | `.flac` | Hi-Res badge support (16-bit / 24-bit) |
| **WAV** | `.wav` | Uncompressed PCM playback |
| **MP3** | `.mp3` | Full ID3 metadata & embedded cover art |
| **AAC / M4A** | `.m4a`, `.aac` | Low-overhead high-efficiency audio |
| **OGG / Opus** | `.ogg`, `.opus` | Modern open-source lossy codecs |
| **WMA / ALAC** | `.wma`, `.alac` | Supported via device codecs & SAF import |
| **Lyrics** | `.lrc` | Sidecar timestamped & plain-text lyrics |

---

## Architecture & Tech Stack

GlassPulse Audio follows a reactive **MVVM** architecture with unidirectional state flow (`StateFlow` + `combine`), local **Room** persistence, and a singleton playback engine synchronized with an Android Foreground Service.

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material Design 3 (Edge-to-Edge) |
| **State & Concurrency** | AndroidX ViewModel, Kotlin Coroutines & Flow |
| **Local Database** | Room (KSP) — cached tracks, playlists, album progress, lyrics, EQ presets, hidden folders/tracks/albums |
| **Audio Engine** | Android `MediaPlayer`, `AudioManager` Focus, `Equalizer`, `BassBoost`, `Virtualizer` |
| **Background Media** | `ForegroundService` (`mediaPlayback`) + `MediaSessionCompat` + `NotificationCompat.MediaStyle` |
| **Image Loading & Palette** | Coil Compose + custom downsampled hue-bucket color extractor |

### Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, runtime permissions & resume sync
├── MusicApplication.kt              # Application initialization
├── data/local/
│   ├── AppDatabase.kt               # Room database definition
│   ├── Entities.kt                  # Track, Playlist, Lyrics, Progress, Hidden & EQ tables
│   ├── PlayerDao.kt                 # Queries & atomic sync transactions
│   └── PlayerRepository.kt          # Data repository layer
├── model/
│   ├── Album.kt                     # Album aggregation & formatting
│   ├── AudioModels.kt               # Themes, tabs, EQ settings, play modes & LRC parser
│   └── AudioTrack.kt                # Track model & Hi-Res metadata
├── player/
│   ├── AudioEngine.kt               # Singleton playback, queue, anti-pop fade-in & DSP FX
│   └── MusicPlaybackService.kt      # Foreground service, MediaSession & rich media notification
├── scanner/
│   └── AudioScanner.kt              # MediaStore & SAF scanner, deduplication & safe deletion
└── ui/
    ├── components/                  # Ambient mesh, visualizer, floating nav, mini player,
    │                                # queue, lyrics, equalizer, folder manager, theme sheets
    ├── screens/
    │   ├── LibraryScreen.kt         # Main tabbed Liquid Glass shell
    │   ├── HomeTabContent.kt        # Personalized Home dashboard
    │   ├── PlaylistsTabContent.kt   # Playlists manager & detail view
    │   ├── FavoritesTabContent.kt   # Favorited tracks collection
    │   ├── AlbumDetailNowPlayingSheet.kt  # Full Now Playing & album tracklist sheet
    │   └── PlayerViewModel.kt       # Reactive library, playback, lyrics & folder state
    └── theme/                       # Liquid Glass modifiers, colors & ArtworkColorExtractor
```

---

## Permissions

GlassPulse Audio only requests the minimum permissions required for offline local music playback:

| Permission | Purpose |
| :--- | :--- |
| `READ_MEDIA_AUDIO` *(Android 13+)* / `READ_EXTERNAL_STORAGE` *(Android 7–12)* | Scan and play local music files stored on your device |
| `POST_NOTIFICATIONS` *(Android 13+)* | Display playback controls in the notification shade & lock screen |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep music playing reliably when the app is minimized or swiped away |
| `WAKE_LOCK` | Prevent CPU sleep interruptions during active background playback |
| `MODIFY_AUDIO_SETTINGS` | Apply optional 5-band Equalizer, Bass Boost, and 3D Spatial DSP effects |

---

## Building Locally

### Prerequisites
- **Android Studio** (Ladybug or newer recommended)
- **JDK 17**
- **Android SDK 36** (`minSdk 24`, `targetSdk 36`)

### Build Commands

```bash
# Clone the repository
git clone https://github.com/<your-username>/<your-repo>.git
cd <your-repo>

# Build a Debug APK
./gradlew :app:assembleDebug

# Run local JVM unit tests
./gradlew :app:testDebugUnitTest
```

The generated Debug APK will be located at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Automated APK Releases

This repository includes a ready-to-use GitHub Actions workflow at `.github/workflows/release-apk.yml` that builds an installable APK, computes a `.sha256` checksum, and publishes both to **GitHub Releases**.

### How to Publish a Release
1. **By Git Tag** — Push any tag starting with `v` (for example `v1.0.0`):
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
2. **Manual Trigger** — Open the **Actions** tab on GitHub, select **Build & Release Android APK**, and click **Run workflow**.

### Release Signing (Optional)
- Without signing secrets configured, the workflow automatically builds a ready-to-install **debug** APK.
- To publish **signed release** APKs, add these three secrets under **Settings → Secrets and variables → Actions**:
  - `KEYSTORE_BASE64` — Base64-encoded `.jks` upload keystore (with key alias `upload`)
  - `STORE_PASSWORD` — Keystore password
  - `KEY_PASSWORD` — Key password

---

<div align="center">

**Built for pure offline listening.**

</div>
