<img align="right" src="website/assets/brc-bird.png" alt="" width="78">

# Blackbird Radio Club (BRC)

**From radio to your playlist.** Keep the radio playing. Use the artist and title on your Android player or check recent BBC tracks, then save a recording to a playlist.

## [Download BRC 0.8.2 for Android](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/Blackbird-Radio-Club-0.8.2.apk)

**Free and open source · Android 8.0+ · 7.27 MB · Build 82 · Unsigned Media Ltd**

[BRC website](https://brc.streamit2.me/) · [Watch the 57-second guide](https://brc.streamit2.me/#watch) · [Install or update](docs/INSTALL.md) · [Unsigned Media Apps](https://apps.streamit2.me/blackbird-radio-club/) · [F-Droid updates](docs/INSTALL.md#f-droid-updates) · [Verify the APK](android/docs/RELEASE.md) · [Save the illustrated guide](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/BRC-Android-Guide.html)

**BlackYT is now Blackbird Radio Club.** Keep your current Android app installed and choose **Update** to keep your playlists, favourites and saved finds. If you already have BRC 0.8.2 from Unsigned Media Apps, you have the same signed file. There’s no need to install it again.

1. Download **Blackbird-Radio-Club-0.8.2.apk** on your Android phone. You don’t need a GitHub account or a computer.
2. Open it from Downloads. If Android asks, allow only the browser or file manager you recognise and trust. Check the name **Blackbird Radio Club**.
3. Choose **Install** for a new copy or **Update** for an existing one. Turn any temporary install permission off afterwards.

**Keep Play Protect on.** If Chrome says “File might be harmful”, choose **Cancel**. If a scan fails, Android blocks the app or Play Protect flags it as harmful, stop. [See the two messages and what to do](docs/INSTALL.md#chrome-and-play-protect).

[![The BRC website showing Music Radar on Android and the included radio stations](docs/images/brc-website.png)](https://brc.streamit2.me/)

## Find a track while the radio plays

1. Open **Radar → Find live track**. For BBC Sounds, choose your station and check the recent songs. If you’ve rewound the show, look at the earlier entries.
2. If your phone’s player shows an artist and title, tap **Read player**. Check the order or swap them. When you only see a programme or rewind time, use the station list.
3. Tap **＋ Playlist** to search YouTube Music. Check the mix and length, then choose **＋ Add** or **＋ New playlist**. **Save find** keeps the credit for later.

For a shortcut, add **BRC Find track** to Quick Settings. **Read player** needs optional Android notification access on Android 8.1 and later. This can expose private notifications. BRC ignores notification content and checks media sessions on demand. BBC station lookup works with access off. [See the screens and privacy choices](docs/MUSIC-RADAR.md#find-live-track) · [Website walkthrough](https://brc.streamit2.me/#find-track)

## Try Music Radar

Start with **Rinse FM**, **NTS**, **Worldwide FM** or **Streamit2.me’s Unsigned Radio**. Find stations by name or genre, add your own shows and star your favourites. Live and Catch-up open the broadcaster’s player.

On BBC Radio 1Xtra we found Skepta’s *Aloe Vera (feat. Asake)* in DJ Target’s show. [Follow the five steps](docs/MUSIC-RADAR.md) or [try the interactive tour](https://brc.streamit2.me/#radar).

<p>
  <img src="website/assets/radar/radar-xtra-starred.png" width="30%" alt="DJ Target starred in the BBC Radio 1Xtra schedule">
  <img src="website/assets/radar/radar-tracklist.png" width="30%" alt="The episode tracklist with a Playlist button beside each song">
  <img src="website/assets/radar/playlist.png" width="30%" alt="Aloe Vera saved in the 1Xtra finds playlist">
</p>

Use **＋ Playlist** beside a credit, check the recording, then pick a playlist. If you can’t find the right mix, bookmark the credit in **Saved finds**. BBC and NTS tracklists vary by episode.

## Listen on the go

- Search **Music** for songs, **All videos** for interviews and talks or **Creators** for channels. Save an episode in **Library** to return to your place.
- Tap a result to play from that point in the list. **Add** queues it without interrupting the current track. [How the queue works](docs/AUTO-CONTINUATION.md)
- Before a journey, start your playlist on Wi-Fi. A green check means a complete item is temporarily ready offline. [Journey buffer](docs/JOURNEY-BUFFER.md) holds up to 256 MiB for up to six hours per item. Android may clear it sooner.

Your library stays on your phone. BRC has no account or cloud library. Online requests go to services including Radio Browser, the BBC, NTS and YouTube. BRC uses NewPipeExtractor for YouTube search and audio, including screen-off playback. Use only services and recordings you have permission to use. [Privacy](android/PRIVACY.md) · [Streaming and service limits](DISCLAIMER.md)

## Help and source

| I want to… | Where to go |
| --- | --- |
| Install on a phone or keep my library | [Illustrated steps](docs/INSTALL.md) · [Latest release](https://github.com/ezzye/BlackYT/releases/latest) |
| Read or share the guide offline | [Download the HTML file](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/BRC-Android-Guide.html) · [Read online](https://brc.streamit2.me/BRC-Android-Guide.html) |
| Find a show or fix playback | [Music Radar](docs/MUSIC-RADAR.md) · [Questions](docs/FAQ.md) · [Troubleshooting](docs/TROUBLESHOOTING.md) |
| Check the download or rebuild it | [Release checks](android/docs/RELEASE.md) · [Test record](android/docs/verification-v0.8.2.json) · [Android code](android/) |
| Understand or improve BRC | [Architecture](docs/ARCHITECTURE.md) · [Website](website/) · [Contributing](CONTRIBUTING.md) · [Roadmap](ROADMAP.md) |
| Look up an earlier version | [Release history](docs/HISTORY.md) · [Original film](docs/PROMO.md) · [Retired phone prototype](docs/LEGACY-PHONE.md) |

The Android app is licensed under [GPL-3.0-or-later](android/LICENSE). See [Android notices](android/NOTICE) and [third-party credits](THIRD_PARTY_NOTICES.md). The repository name and Android ID `uk.blackyt.app` remain for continuity. Older prototypes have separate terms.

[Report a bug](https://github.com/ezzye/BlackYT/issues/new/choose) or email [blackyt@streamit2.me](mailto:blackyt@streamit2.me) for private support, security or rights questions.
