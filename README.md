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
- [Roadmap](#roadmap)
- [Credits](#credits)
- [License](#license)
- [Generative AI Disclosure](#generative-ai-disclosure)

## Key Features

### Playback & Audio Engine
- **Gapless Playback & A–B Loop** – Smooth zero-interruption transitions, precision A–B segment looping, and playback speed/pitch controls.
- **Cached Waveform Seekbar** – Instant prefetched audio waveforms with scrubbing playhead highlights and haptic feedback.
- **Built-in Equalizer & AutoEq** – Powerful EQ with up to 15 configurable bands, customizable profiles, and AutoEq headphone correction profile import.
- **ReplayGain & Tag Scanner** – Maintain consistent volume across tracks with built-in ReplayGain tag scanning.
- **Sleep Timer** – Automatically stop playback after a set duration or at the end of the current song.

### Lyrics
- **Automatic Lyrics Download & Editor** – Automatically fetch, sync, and edit lyrics right inside the app.
- **Word-by-Word Synced Lyrics** – Real-time word-level lyric playback.
- **Translated Lyrics Support** – Display dual-language lyrics via TTML or LRC with translations.

### Personalization & Adaptive UI
- **Customizable Now Playing Styles & Live Previews** – Choose from *Card*, *Classic*, *Compact*, *Full*, and *Simple* player styles with interactive live previews and a quick round/rounded album art toggle.
- **Material You & Custom Theme Colors** – Dynamic Material 3 theming with customizable primary, surface, and highlight colors.
- **Modern Jetpack Compose UI** – Smooth Compose screens for Settings, Tag Editors, Play Info, Queue, Detail Lists, Onboarding, What's New changelog, and Crash/Error reporting.
- **Adaptive Phone, Foldable & Tablet Layouts** – Two-pane master-detail library views with haptic feedback, Car & Desk Dashboard modes, Jetpack Glance home screen widgets, keyboard shortcuts, and dynamic app shortcuts.

### Library & Metadata
- **Multi-Artist Support** – Automatically split and index collaborative artist tags (such as `feat.`, `;`, `/`, `,`, `&`) with customizable separators and smart handling for band names.
- **Smart Playlists** – Auto-generated collections including *Favorites*, *History*, *Top Tracks*, *Recently Added*, *Not Recently Played*, *Never Played*, *Most Skipped*, *Forgotten Favorites*, and *Lossless Audio*.
- **Tag & Batch Tag Editor** – Edit song, album, and artist metadata or batch-edit tags and cover art across multiple tracks with MusicBrainz lookup.
- **Folder Browsing & Playlist Sync** – Play songs directly from any folder, filter with blacklist/whitelist rules, and sync folders as playlists.
- **Automatic Artist Images & Backup/Restore** – Fetch artist artwork automatically and back up or restore your app settings and playlists.

### Connected Experiences
- **Native Scrobbling** – Seamlessly sync listening history with **Last.fm** and **ListenBrainz**.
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

## Roadmap

- [x] Multi-artist support (split & index properly)
- [x] Independent library scanner (no MediaStore dependency)
- [ ] Improved genre handling
- [ ] Last.fm integration (import/export playback data)
- [ ] Enhanced artist pages (separate albums and singles visually)
- [ ] Jellyfin & Navidrome integration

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
