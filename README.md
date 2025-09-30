<div align="center">

<img src="app\src\main\res\mipmap-xxxhdpi\ic_launcher_round.webp"  width=160 height=160  align="center">

# AudioDeck

### A modern, Material 3 local music player built for smooth offline listening

[![Platform](https://img.shields.io/badge/Platform-Android-green.svg?logo=android)](https://android.com/)
[![API](https://img.shields.io/badge/API-34%2B-green.svg?style=flat&logo=android)]()
[![License: GPL v3](https://img.shields.io/github/license/mardous/BoomingMusic?color=orange&label=License&logo=gnu)](LICENSE.txt)

</div>

## 🎶 Key Features
- **Automatic Lyrics Download & Editing**: Automatically download and sync lyrics with your music, and edit them to your preference.
- **Gapless Playback**: Enjoy uninterrupted transitions between tracks for a seamless listening experience.
- **Built-in Equalizer**: Fine-tune your audio with a built-in equalizer, and customize or share your settings.
- **Smart Playlists**: Automatically create playlists like Recently Played, Most Played, and History.
- **Bluetooth & Headset Support**: Control your music seamlessly via Bluetooth or wired headsets.
- **Word-by-word Synced lyrics**: Enhanced lyrics disaplay.
- **Android Auto Support**: Fully integrated with Android Auto for hands-free listening on the go.
- **Material You Design**: Support for Android's Material You design system, offering dynamic theming and a modern look.
- **Folder-based Browsing**: Play your music from any folder on your device.
- **Sleep Timer**: Set a sleep timer to automatically stop playback after a set time.

## ⚙️ Additional Features
- Monet-themed icons (Android 13+)
- Browse and organize music by songs, albums, artists, playlists, genres, and year
- Tag editor for editing song metadata
- Smart auto playlists (Recently Played, Most Played, History)
- ReplayGain support
- Automatic download of artist images
- Blacklist and whitelist support

## 📱 Screenshots

### Phone
<div align="center">
<img src="images\phone\original\phoneScreenshot (1).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (2).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (3).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (4).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (5).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (6).jpg" width="30%" />
<img src="images\phone\original\phoneScreenshot (7).jpg" width="30%" />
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
</div>


## ✅ Planned
- [ ] 📦 Custom music library scanner (fully independent from MediaStore)
- [ ] 🎨 Multiple artist support (splitting and indexing songs with multiple artists)
- [ ] 🎵 Improved genre handling (same logic as multiple artists)
- [ ] 🔁 Last.fm integration (import most played songs, possibly export support too)
- [ ] 💿 Artist page improvements (differentiate albums and singles visually)

## 💿 Supported formats
AudioDeck relies on native [MediaPlayer API](https://developer.android.com/guide/topics/media/mediaplayer) for audio files reproduction.
You can visit [this page](https://developer.android.com/guide/topics/media/media-formats) for detailed
information about MediaPlayer API file and format support.

## 🔒 Requested permissions
Our app requires only the necessary permissions for its operation, therefore, you can read [this document](PERMISSIONS.md)
to obtain more details about each permission and why it is required.

## 📌 Android Auto users
If AudioDeck does not appear in Android Auto, follow these steps to enable it:

1. Open Android Auto settings.
2. Scroll to the bottom and tap on the version several times to enable developer settings.
3. Tap the three-dot menu in the top-right corner and select "Developer settings".
4. Enable "Unknown sources".

## 👏 Credits
AudioDeck is built upon the open-source project [Booming Music](https://github.com/mardous/BoomingMusic),
which served as a starting point for many features and functionality in this app.

It is also important to mention:

- [AMLV](https://github.com/dokar3/amlv)
- [LRCLib](https://lrclib.net/)
- [spotify-lyrics-api](https://github.com/akashrchandran/spotify-lyrics-api) by [Akash R Chandran](https://github.com/akashrchandran)
- [Alex](https://github.com/Paxsenix0)

## ⚖️ License
AudioDeck is released under the GNU General Public License, which can be found [here](LICENSE.txt).
