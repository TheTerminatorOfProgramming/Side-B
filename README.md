<div align="center">

<img src="app\src\main\res\mipmap-xxxhdpi\ic_launcher_round.webp"  width=160 height=160  align="center" alt="AudioDeck icon">

# 🎵 AudioDeck

### A modern, Material 3 local music player built for smooth offline listening

[![Platform](https://img.shields.io/badge/Platform-Android-green.svg?logo=android)](https://android.com/)
[![API](https://img.shields.io/badge/API-34%2B-blue?style=flat&logo=android)]()
[![license](https://img.shields.io/badge/license-GPLv3-orange?style=flat)](LICENSE.txt)
</div>

## 🗂️ Table of Contents

- [✨ Key Features](#-key-features)
- [📸 Screenshots](#-screenshots)
- [💻 Tech Stack](#-tech-stack)
- [🧩 Roadmap](#-roadmap)
- [🎧 Supported Formats](#-supported-formats)
- [🔐 Permissions](#-permissions)
- [🚘 Android Auto Setup](#-android-auto-setup)
- [🙌 Credits](#-credits)
- [⚖️ License](#-license)

## ✨ Key Features

- 🎼 **Automatic Lyrics Download & Editing** – Automatically fetch, sync, and edit lyrics with ease.
- 💬 **Word-by-Word Synced Lyrics** – Enjoy immersive real-time lyric playback with word-level timing.
- 🌍 **Translated Lyrics Support** – Display dual-language lyrics via TTML or LRC with translations.
- 🔊 **Built-in Equalizer** – Fine-tune your sound, customize your presets, and share them.
- 🔄 **Gapless Playback** – Smooth transitions between songs with zero interruption.
- 🧠 **Smart Playlists** – Auto-generated lists like *Recently Played*, *Most Played*, and *History*.
- 📈 **Native Scrobbling** – Seamlessly sync your listening history with **Last.fm** and **ListenBrainz**.
- 🚗 **Android Auto Integration** – Full hands-free experience on the road.
- 🎨 **Material You Design** – Dynamic theming for a modern and personal interface.
- 📂 **Folder Browsing** – Play songs directly from any folder.
- ⏰ **Sleep Timer** – Automatically stop playback after a set time.
- 🔖 **Tag Editor** – Edit song metadata such as title, artist, and album info.
- 🔉 **ReplayGain Support** – Maintain consistent volume across all tracks.
- 🖼️ **Automatic Artist Images** – Download artist artwork for a polished library look.
- 🚫 **Library Filtering** – Easily exclude or include folders with blacklist/whitelist options.
- 🚫 **Monochrome Icon** – Monet-themed icon using Material 3.

## 📸 Screenshots

### Phone
<div align="center">
<img src="images\phone\original\phoneScreenshot (1).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (2).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (3).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (4).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (5).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (6).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (7).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (8).jpg" width="30%" />
</div>

### Tablet
<div align="center">
<img src="images\tablet\original\tabletScreenshot (1).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (2).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (3).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (4).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (5).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (6).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (7).jpg" width="30%" />
<img src="images\tablet\original\tabletScreenshot (8).jpg" width="30%" />
</div>

### 💻 Tech Stack

| Layer                   | Technology                                                     |
|:------------------------|:---------------------------------------------------------------|
| 🎧 Audio Engine         | [Media3 ExoPlayer](https://developer.android.com/media/media3) |
| 🧱 Architecture         | MVVM + Repository Pattern                                      |
| 💾 Persistence          | Room Database                                                  |
| ⚙️ Dependency Injection | [Koin](https://insert-koin.io/)                                |
| 🧵 Async                | Kotlin Coroutines & Flow                                       |
| 🧩 UI                   | Android Views + Jetpack Compose (hybrid)                       |
| 🖼️ Image Loading        | [Coil](https://coil-kt.github.io/coil/)                        |
| 🎨 Design               | Material 3 / Material You                                      |
| 🗣️ Language            | Kotlin                                                         |

## 🧩 Roadmap

- [ ] 📦 Independent library scanner (no MediaStore dependency)
- [ ] 🎨 Multi-artist support (split & index properly)
- [ ] 🎵 Improved genre handling
- [ ] 🔁 Last.fm integration (import/export playback data)
- [ ] 💿 Enhanced artist pages (separate albums and singles visually)
- [ ] 📺 Experimental Android TV support (if enough demand!)

## 🎧 Supported Formats

AudioDeck uses [Media3](https://developer.android.com/media/media3) for audio playback.
See [ExoPlayer’s supported formats](https://developer.android.com/media/media3/exoplayer/supported-formats) for complete details.

## 🔐 Permissions

We request only what’s essential.
Read [PERMISSIONS.md](PERMISSIONS.md) for details on why each permission is required.

## 🚘 Android Auto Setup

If AudioDeck doesn’t appear in Android Auto:

1. Open **Android Auto settings**.
2. Scroll down and tap the **version number** several times to enable developer mode.
3. Open **Developer settings** from the top-right menu.
4. Enable **Unknown sources**.

## 🙌 Credits

Inspired by [Booming Music](https://github.com/mardous/BoomingMusic).
Also thanks to:

- [AMLV](https://github.com/dokar3/amlv)
- [LRCLib](https://lrclib.net/)
- [Better Lyrics](https://better-lyrics.boidu.dev/)
- [SimpMusic Lyrics](https://github.com/maxrave-dev/SimpMusic)
- [Alex](https://github.com/Paxsenix0)

## ⚖️ License

```
GNU General Public License - Version 3

Copyright (C) 2025 TheTerminatorOfProgramming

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

<p align="center"><a href="#readme">⬆️ Back to top</a></p>
