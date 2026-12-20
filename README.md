<div align="center">

<img src="icons/icon/release/static/drawable-hdpi/icon_web.webp" width="160" height="160" alt="AudioDeck icon">

# AudioDeck

### Clean & fast Android music player with powerful features. Successor to Apex Music

[![Platform](https://img.shields.io/badge/Platform-Android-green.svg?style=for-the-badge&logo=android)](https://android.com/)
[![API](https://img.shields.io/badge/API-36%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com/tools/releases/platforms)
[![Version](https://img.shields.io/badge/Version-3.2.0-blue.svg?style=for-the-badge)](https://github.com/TheTerminatorOfProgramming/AudioDeck/releases)
[![License](https://img.shields.io/badge/License-GPLv3-orange.svg?style=for-the-badge)](LICENSE.txt)

<a href="https://github.com/TheTerminatorOfProgramming/AudioDeck/releases"><img src="assets/badge-github.png" height="60" alt="GitHub Releases"></a>

</div>

## Table of Contents

- [Key Features](#key-features)
- [Screenshots](#screenshots)
  - [Phone](#phone)
  - [Foldable](#foldable)
    - [Foldable Portrait](#foldable-portrait)
    - [Foldable Landscape](#foldable-landscape)
  - [Tablet](#tablet)
    - [Tablet Portrait](#tablet-portrait)
    - [Tablet Landscape](#tablet-landscape)
- [Building from Source](#building-from-source)
- [Credits](#credits)
- [License](#license)
- [Generative AI Disclosure](#generative-ai-disclosure)

## Key Features

### Playback & Audio Engine
- **Gapless Playback, Crossfade & A–B Loop** – Zero-interruption transitions, configurable 1–10 second audio crossfade, precision A–B segment looping, Pause on Zero Volume, and playback speed/pitch controls.
- **Bit-Perfect USB DAC Audio** – Deliver bit-exact audio straight to compatible USB DACs with automatic per-track sample rate, channel count, and PCM bit-depth matching, plus automatic DSP bypass while active.
- **Comprehensive Audio Format Support** – Playback, TagLib indexing, waveform, and ReplayGain support for MP3, FLAC, Opus, Ogg Vorbis, AAC/M4A/ALAC, WAV, AIFF, WMA, Matroska/WebM, AC-3/E-AC-3, DSD, APE, WavPack, Musepack, and MIDI.
- **Cached Waveform Seekbar** – Instant prefetched audio waveforms with scrubbing playhead highlights and haptic feedback.
- **Built-in Equalizer & AutoEq** – Powerful EQ with up to 15 configurable bands, customizable profiles, and AutoEq headphone correction profile import.
- **ReplayGain & Tag Scanner** – Maintain consistent volume across tracks with smooth 10 ms ReplayGain ramping, built-in tag scanning, and tag preservation on metadata edits.
- **Sleep Timer** – Automatically stop playback after a set duration or at the end of the current song.

### Lyrics
- **Automatic Lyrics Download & Editor** – Automatically fetch, sync, and edit lyrics right inside the app with floating editor and sync-delay controls.
- **Word-by-Word & Centered Synced Lyrics** – Real-time word-level lyric playback with vertically centered scrolling and an optional Lyrics Over Album Art view.
- **Pinch-to-Zoom Font Sizing** – Optional two-finger pinch gesture directly on the lyrics screen to adjust font size on the fly.
- **Translated Lyrics Support** – Display dual-language lyrics via TTML or LRC with translations.

### Personalization & Adaptive UI
- **Full Jetpack Compose UI & Now Playing Styles** – Built in Jetpack Compose with *Bento*, *Card*, *Classic*, *Dock*, and *Fade* player styles, interactive live previews, and a quick round/rounded album art toggle.
- **Material You, Album Art Theme & Custom Colors** – Dynamic Material 3 theming, live Album Art color extraction with 1-tap Copy to Custom Theme, and customizable primary, surface, and highlight colors.
- **Floating Navigation Chrome & Capsule Alphabet Bar** – Swipe-to-switch floating bottom bar on phones, collapsible floating navigation rail on tablets & foldables, floating rounded miniplayer, and a color-matched capsule Alphabet Index Bar.
- **4-Way Dockable Queue** – Dock the live playback queue to the Top, Right, Bottom, or Left on large screens, keep it Always Visible, and optionally move the queue header bar to the bottom.
- **Adaptive Phone, Foldable & Tablet Layouts** – Two-pane master-detail library and search views with unified two-pane menus, seamless foldable unfold promotion, configurable Top/Bottom floating controls, Car & Desk Dashboard modes, Jetpack Glance widgets, keyboard shortcuts, and dynamic app shortcuts.
- **Limited & Full Experience Modes** – Switch anytime between a streamlined Classic experience and the full feature set.
- **Experimental Features** – Optional *UI Effects* (*Frosted Glass*, *Liquid Glass*, *Ambient Glow*, *Soft Depth*, *Brushed Metal*), *In-App Music Videos* with captions, and *Song Trivia*.

### Library & Metadata
- **Independent Multi-Format Library Scanner** – Fast Room- and TagLib-backed scanner with no MediaStore dependency—automatically adds your internal `Music` folder with incremental background rescans and custom folder selection.
- **Multi-Artist & Multi-Genre Support** – Automatically split and index collaborative artist tags (such as `feat.`, `;`, `/`, `,`, `&`) and multi-genre tags with customizable separators, band-name exceptions, and case-insensitive deduplication.
- **Enhanced Artist Pages** – Visually separates full albums from singles/EPs on artist detail screens.
- **Smart Playlists** – Auto-generated collections including *Favorites*, *History*, *Top Tracks*, *Recently Added*, *Not Recently Played*, *Never Played*, *Most Skipped*, *Forgotten Favorites*, and *Lossless Audio*.
- **Tag & Batch Tag Editor** – Edit song, album, and artist metadata or batch-edit tags and cover art across multiple tracks with **MusicBrainz** and **Discogs API** lookup & 1-tap auto-fill.
- **Folder Browsing, Playlist Sync & Backup/Restore** – Play directly from folders, filter with blacklist/whitelist rules, sync folders as playlists, fetch artist artwork automatically, and back up or restore your settings and playlists.

### Connected Experiences
- **Native Scrobbling** – Seamlessly sync listening history with **Last.fm** and **ListenBrainz**.
- **Google Cast** – Stream local library tracks directly to Cast-enabled devices.
- **Android Auto Integration** – Full hands-free browsing and playback on the road.

## Screenshots

### Phone
|<img src="images/preview%20images/3.converted/phone/card.webp" width="180" alt="Phone Card"/>|<img src="images/preview%20images/3.converted/phone/classic.webp" width="180" alt="Phone Classic"/>|<img src="images/preview%20images/3.converted/phone/compact.webp" width="180" alt="Phone Compact"/>|<img src="images/preview%20images/3.converted/phone/full.webp" width="180" alt="Phone Full"/>|<img src="images/preview%20images/3.converted/phone/simple.webp" width="180" alt="Phone Simple"/>|
|:-----:|:-----:|:-----:|:-----:|:-----:|
| Card | Classic | Compact | Full | Simple |

### Foldable
#### Foldable Portrait
|<img src="images/preview%20images/3.converted/foldable/portrait/card.webp" width="180" alt="Foldable Portrait Card"/>|<img src="images/preview%20images/3.converted/foldable/portrait/classic.webp" width="180" alt="Foldable Portrait Classic"/>|<img src="images/preview%20images/3.converted/foldable/portrait/compact.webp" width="180" alt="Foldable Portrait Compact"/>|<img src="images/preview%20images/3.converted/foldable/portrait/full.webp" width="180" alt="Foldable Portrait Full"/>|<img src="images/preview%20images/3.converted/foldable/portrait/simple.webp" width="180" alt="Foldable Portrait Simple"/>|
|:-----:|:-----:|:-----:|:-----:|:-----:|
| Card | Classic | Compact | Full | Simple |

#### Foldable Landscape
|<img src="images/preview%20images/3.converted/foldable/landscape/card.webp" width="180" alt="Foldable Landscape Card"/>|<img src="images/preview%20images/3.converted/foldable/landscape/classic.webp" width="180" alt="Foldable Landscape Classic"/>|<img src="images/preview%20images/3.converted/foldable/landscape/compact.webp" width="180" alt="Foldable Landscape Compact"/>|<img src="images/preview%20images/3.converted/foldable/landscape/full.webp" width="180" alt="Foldable Landscape Full"/>|<img src="images/preview%20images/3.converted/foldable/landscape/simple.webp" width="180" alt="Foldable Landscape Simple"/>|
|:-----:|:-----:|:-----:|:-----:|:-----:|
| Card | Classic | Compact | Full | Simple |

### Tablet
#### Tablet Portrait
|<img src="images/preview%20images/3.converted/tablet/portrait/card.webp" width="180" alt="Tablet Portrait Card"/>|<img src="images/preview%20images/3.converted/tablet/portrait/classic.webp" width="180" alt="Tablet Portrait Classic"/>|<img src="images/preview%20images/3.converted/tablet/portrait/compact.webp" width="180" alt="Tablet Portrait Compact"/>|<img src="images/preview%20images/3.converted/tablet/portrait/full.webp" width="180" alt="Tablet Portrait Full"/>|<img src="images/preview%20images/3.converted/tablet/portrait/simple.webp" width="180" alt="Tablet Portrait Simple"/>|
|:-----:|:-----:|:-----:|:-----:|:-----:|
| Card | Classic | Compact | Full | Simple |

#### Tablet Landscape
|<img src="images/preview%20images/3.converted/tablet/landscape/card.webp" width="180" alt="Tablet Landscape Card"/>|<img src="images/preview%20images/3.converted/tablet/landscape/classic.webp" width="180" alt="Tablet Landscape Classic"/>|<img src="images/preview%20images/3.converted/tablet/landscape/compact.webp" width="180" alt="Tablet Landscape Compact"/>|<img src="images/preview%20images/3.converted/tablet/landscape/full.webp" width="180" alt="Tablet Landscape Full"/>|<img src="images/preview%20images/3.converted/tablet/landscape/simple.webp" width="180" alt="Tablet Landscape Simple"/>|
|:-----:|:-----:|:-----:|:-----:|:-----:|
| Card | Classic | Compact | Full | Simple |

## Building from Source

- **Requirements:** Android Studio (with JDK 21) and Android SDK `compileSdk = 37` (`minSdk = 36`).
- **Build & Test:**
  ```bash
  ./gradlew :app:assembleAlpha :app:testAlphaUnitTest
  ```
- See [CONTRIBUTING.md](CONTRIBUTING.md) and [PERMISSIONS.md](PERMISSIONS.md) for contribution guidelines and permission details.

## Credits

Built upon the work of [Booming Music](https://github.com/mardous/BoomingMusic). Also thanks to:

- [Gramophone](https://github.com/FoedusProgramme/Gramophone)
- [AutoEq](https://github.com/jaakkopasanen/AutoEq)
- [AMLV](https://github.com/dokar3/amlv)
- [LRCLib](https://lrclib.net/)
- [Better Lyrics](https://better-lyrics.boidu.dev/)
- [Lyrically API](https://lyrics.paxsenix.org/) (by [Alex](https://github.com/Paxsenix0))

## License

```
GNU General Public License - Version 3

Copyright (C) 2025-2026 TheTerminatorOfProgramming

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <http://www.gnu.org/licenses/>.
```

---

## Generative AI Disclosure

This project was developed with the assistance of generative AI tools.
* **Google Gemini** was utilized for code generation, auto-completion, and debugging assistance.

All AI-generated code and content were thoroughly reviewed, tested, and edited by the author to ensure quality, security, and correctness.

<p align="center"><a href="#audiodeck">Back to top</a></p>
