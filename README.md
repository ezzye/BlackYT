# BlackYT for Android

Play music and spoken videos, discover radio shows and turn the tracks you hear into your own playlists.

## [Download BlackYT for Android ↓](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk)

**Android 8.0 or newer · BlackYT.apk · 7.26 MB · [v0.8.0 with Music Radar](https://github.com/ezzye/BlackYT/releases/tag/v0.8.0)**

1. Tap the download above on your phone. Open **BlackYT.apk** from **Downloads**.
2. If asked, allow only the app you used to open it, such as Chrome, Files or Download Manager. Choose **Install** for a first copy or **Update** to keep your library. **Leave the existing app installed.**
3. Turn that permission back off if you enabled it. Open **BlackYT → Radar**.

Keep Play Protect on. If Android flags the file or blocks installation, stop and [check the message](docs/TROUBLESHOOTING.md#download-and-installation).

[Step-by-step instructions](docs/INSTALL.md) · [Check the APK](android/docs/RELEASE.md#check-the-apk) · [Save the offline guide](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT-Android-Guide.html)

**Reading on a computer?** Scan this code with your phone to open the [installation guide on GitHub](https://github.com/ezzye/BlackYT/blob/main/docs/INSTALL.md). You can download without signing in. The green **Code** button and **Source code** archives are for developers.

<a href="https://github.com/ezzye/BlackYT/blob/main/docs/INSTALL.md"><img src="docs/images/install-qr.png" width="158" height="158" alt="Open the BlackYT installation guide on GitHub"></a>

## Try Music Radar

Start with Rinse FM, NTS, Worldwide FM or Streamit2.me’s Unsigned Radio. Use **Find stations** to browse 71 BBC services and search the internet. Add your own station or show with **＋ Add**. Star favourites to keep them easy to reach.

1. In **Radar → Find shows**, search for **1Xtra** and choose **BBC Radio 1Xtra**.
2. Tap **7 days** and search for **DJ Target**. Star the show to keep it in **★ Favourites**.
3. Tap the show and pick an episode. Beside a listed track, tap **＋ Playlist**. BlackYT searches by artist and title. Check the version, then choose a playlist or create one.

<p>
  <img src="docs/images/radar-xtra-starred.png" width="200" alt="DJ Target starred on BBC Radio 1Xtra">
  <img src="docs/images/radar-tracklist.png" width="200" alt="The Double Embargo! episode with tracks and Playlist buttons">
  <img src="docs/images/radar-picker.png" width="200" alt="A matching recording ready to add to a BlackYT playlist">
</p>

BBC and NTS credits depend on the episode. If the right mix is missing, bookmark the credit in **Saved finds**. Live and catch-up listening opens at the broadcaster. BlackYT does not rebroadcast radio.

[Music Radar guide](android/README.md#music-radar) · [Privacy](android/docs/PRIVACY.md#music-radar) · [What we tested](android/docs/verification-v0.8.0.json)

## Documentation and source

- [Installation and updates](docs/INSTALL.md) · [FAQ](docs/FAQ.md) · [Troubleshooting](docs/TROUBLESHOOTING.md)
- [Use BlackYT and build the Android app](android/README.md) · [Release checks](android/docs/RELEASE.md) · [Source for v0.8.0](https://github.com/ezzye/BlackYT/tree/v0.8.0/android)
- [Product website](https://blackyt.streamit2.me/) · [Website source](website/) · [Android licence](android/LICENSE) · [Notices](android/NOTICE)

The Android app uses NewPipe Extractor on the phone and AndroidX Media3 for playback. The Android component is GPL-3.0-or-later. An iPhone and iPad version is planned. There is no release date yet.

## Contribute to BlackYT

Help improve accessibility, search, design, documentation or testing. You do not need to write code: bug reports, clearer instructions and feature ideas are welcome. Start with [the contribution guide](CONTRIBUTING.md), or [download its offline HTML copy](CONTRIBUTING.html). It explains issues, browser-based edits, forks, pull requests, build checks and licensing. Project contact: **blackyt@streamit2.me** · Unsigned Media Ltd.

**Educational use only: this project should not be used to break the law.** Respect copyright, creators' rights, applicable platform terms and access restrictions. Read the [full disclaimer](DISCLAIMER.md).

<details>
<summary>Earlier releases and playback checks</summary>

## v0.7.0-rc5: continue through the list

Tap a row in a playlist, search results, creator videos, suggestions, saved episodes or history to start the displayed list at that item. Playback continues through the loaded list and stops at its end; load more results before selecting a row to include them. Add still appends to the queue. A saved episode resumes its position and a shared link keeps its timestamp. Pause and Stop remain in control. When offline, BlackYT skips missing or partial items to the next fully cached, unexpired item in the same queue; if none is ready, it waits for a connection. The queue stays intact. No setting is needed. The saved-episode list supports up to 500 items. See [auto-continuation](docs/AUTO-CONTINUATION.md).

64 unit tests passed; release lint reported zero errors and 26 warnings. Two focused tests passed on the signed Pixel build across the supported list contexts, offline gaps, Stop and 500 items. Six real replay starts and seek-assisted end-of-track continuation passed. Playback was muted; owner audible acceptance remains pending. See [verification evidence](android/docs/verification-v0.7.0-rc5.json).

## v0.7.0-rc4: playlist recovery

Rc4 can refresh a conflicting temporary audio buffer once to help a stuck playlist recover. The buffer display counts the current song only. Update over the existing app to keep saved playlists. See [troubleshooting](docs/TROUBLESHOOTING.md).

## v0.7.0-rc3: offline status and journey preparation

Tiny icons show **✓ Ready offline**, **◐ Part saved**, **○ Needs connection**, or **… Checking** beside each item. Long-press for the written status. Prepare a playlist on Wi-Fi before losing signal; a green check requires a whole saved audio file with a known size and valid expiry. The full player shows RAM-buffered seconds separately. The temporary cache is 256 MiB with a six-hour lifetime; preparation covers the current item and next two queue entries within size/duration limits. It does not automatically download a whole playlist. See the [journey guide](docs/JOURNEY-BUFFER.md) and [website usage guide](https://blackyt.streamit2.me/#underground).

60 unit tests passed. Pixel checks covered actual queue icons, cache-removal refresh, 120 seconds offline with the screen locked, natural next-song transition and automatic recovery. The automated tests were app-muted; audible quality and a real Underground journey remain owner checks.

## Earlier v0.6.0: playlists and playback preparation

Version 0.6.0 adds named local playlists, suggestions to find more music, and optional playback preparation. Select search results and choose **Create playlist** or **Add to playlist**; each result also has a playlist button. Library playlists stay on the phone. **Play playlist** explicitly replaces the queue; **Add all** appends items and preserves current playback. “Find more like these” is optional, uses at most two creator pages and two searches, and returns at most 12 suggestions. Suggestions are never added automatically; “New to this playlist” does not verify upload dates.

Playback preparation targets the next two queued items and first visible item, with up to 384 KiB per item when stable format identity is available and a 32 MiB on-device LRU cache. It is off, unmetered by default, or enabled on mobile data, and is limited to eight items per minute. Turning it off cancels work and clears the cache asynchronously. Missing identity or cache failure falls back to direct playback. Audio still streams directly from YT to the device; this is not an offline download library, and instant starts or Spotify parity are not promised. Very short clips can fit within the byte cap. Existing filters and original-track handling remain; a source-format change may require **Retry current song**.

The signed versionCode 60 APK was installed and checked on a USB-connected Pixel with app data preserved. The owner confirmed audible playback. The device check covered fresh U2 search, selecting two results to create a playlist, optional suggestions added to the playlist, queue addition and append behaviour, and next/previous swipes in the full player. Four instrumentation checks passed: two playlist-store tests, one read-only prefix-cache evidence check (one 393,216-byte file), and one natural-end playback check (247.873 seconds, automatic next-track transition while locked with the screen off over Wi-Fi). The build also passes all 41 JVM unit tests; release lint has zero errors and 19 warnings. No mobile-data result is claimed for v0.6.0. See [versioned verification evidence](android/docs/verification-v0.6.0.json).

BlackYT has no in-app advertising or app analytics SDKs in the inspected build. YT/Google still receives direct search, artwork and streaming requests and the device IP address; creator sponsorships can remain. Read [ads, privacy and preparation details](android/docs/PRIVACY.md). “No trackers anywhere” or “no personal data leaves the phone” would not be accurate promises.

## v0.5.1: original audio

Videos with several language tracks now prefer the creator’s original audio when identified by YT. This fixes the Wes Roth episode selecting an Arabic dub instead of its English original. See the [audio comparison and explanation](android/docs/audio-comparison-v0.5.1.html) and [focused verification](android/docs/verification-v0.5.1.json). Direct streaming, background playback and the queue remain in place.

</details>

## Quick start: find spoken episodes

1. On **Home**, tap **Find a creator**. Enter a name such as **Wes Roth** and search in **Creators** mode. Open the creator to browse their actual Videos page; **Load more episodes** continues the list.
2. Tap the creator bookmark to save their page. Find it again under **Library → Saved creators**; tapping it fetches current videos. Use × in Library to remove a saved creator.
3. Tap an episode row to listen now. The bookmark saves it to **Library** for later; **+** adds it to the current queue. Tap a saved episode to resume, or use its ⋮ menu to play from the beginning or remove it.
4. To browse by interest, tap **Talks & podcasts**, or use **Home → Explore → Edit**. Add your own topic and search phrase. Leave **Music results only** off for talks and spoken episodes. Topics can be edited, moved or removed.
5. In the YT app, **Share → BlackYT** opens a preview. Short `youtu.be` links work, including supported starting times. Playback begins only when you choose the result. You can also paste the shared link into Search.

Library entries are links, metadata and listening progress, not offline audio. Install updates over the existing app: uninstalling or clearing app storage removes local saves and custom topics.

## Daily use

The bottom tabs are **Home**, **Search**, **Radar**, **Library** and **Queue**. Home includes **Jump back in** and editable Explore topics. Search offers **Music**, **All videos**, and **Creators**. All videos can find spoken episodes, talks, and interviews; creator pages show videos and support paging. You can share a supported YT link to BlackYT or open it from another app. BlackYT previews it without autoplay and preserves a supplied start time, including `youtu.be` share links. Save episodes and creators to the on-device Library; saved episodes retain listening progress, and saved creators fetch their latest videos when opened. Episodes with 30 seconds or less remaining resume from the beginning. This is YT video discovery, not a podcast directory: there is no RSS reader, subscription system, or automatic podcast classification. Library metadata and Explore edits stay on the phone; audio normally streams, with temporary cached audio available while unexpired. Recent-play history stores public track metadata and original artwork references locally; clear it using **Home → More (⋮) → Clear listening history**.

Use the compact Search field and its action or keyboard Search/Enter key. Choose **Music** or **All videos** and open **Filters** for optional include-any and exclude-any terms. The last eight search phrases are stored locally and can be cleared. Use **Load more** for further results, up to 200 matches. Tapping a result starts it; **Add** appends it to the FIFO queue. Song thumbnails appear in results and playback surfaces when available.

A miniplayer appears above the bottom navigation only while a track is current. Tapping it opens the full **Now Playing** screen. Use Back to return; seek, Previous, Play/Pause, Next, Queue, and **More** are available there. More includes Stop and Retry. Track starts and button presses show immediate visual feedback. Swipe left or right across the artwork or miniplayer to move through the queue; short vertical drags do not change tracks. The queue is FIFO, does not wrap at either end, and lasts only for the current app session.

Music classification depends on YT metadata and is not guaranteed. BlackYT has no permanent offline download library or sign-in. It streams audio directly over HTTPS from YT's Googlevideo host; no BlackYT cloud relay is involved. YT may change its service and break extraction or playback.

## About BlackYT

BlackYT is an independent educational project. Its creator uses it to listen to songs they wrote and perform. The project aims to help students explore and learn about music regardless of socioeconomic circumstances, with fewer advertising interruptions and low running costs.

## Disclaimer

BlackYT is an independent, unofficial educational project by Unsigned Media Ltd. It is not affiliated with YT or its providers. This project should not be used to break the law. Respect copyright, licences, creators' rights, applicable platform terms and access restrictions. Educational purpose does not itself grant permission to reuse content or avoid restrictions. Access, playback and an ad-free experience are not guaranteed. Read [DISCLAIMER.md](DISCLAIMER.md) for the full notice and contact details.

## v0.5.0 device checks

The phone journey passed for Android Share with a `youtu.be` link and `t=205s`: BlackYT showed a preview without autoplay, then started at 205 seconds when selected. After saving the episode, recreating the Library activity retained the 205-second resume point. A Wes Roth creator search opened its Videos page, loaded another page, saved the creator, and reopened its latest videos from Library. Explore add/edit persisted, and the edited topic launched an All videos search. With the activity finished, Media3 playback continued with the screen locked and display off for 35 seconds; BlackYT was muted during this check. See [verification details](android/docs/verification-v0.5.0.json) for final automated results. Other devices and audible acceptance are not established by these checks.

## Legacy alternative: Termux + Chrome PWA (v0.2.0)

The earlier [v0.2.0 PWA release](https://github.com/ezzye/BlackYT/releases/tag/v0.2.0) is a separate two-part install: a Termux helper and a Chrome home-screen app labelled **BlackYT Phone**. It is not the native APK. Its setup and evidence are documented in the [legacy installation guide](docs/LEGACY-PHONE.md). Choose it only if you need that older route; native Android is the primary install.

## Development

For the native Android app, follow the [Android build instructions](android/README.md#build-from-source).

The Python web app remains available for local development. With Python 3:

```sh
./setup.sh
./start.sh
```

Then open <http://localhost:8765>. The [architecture notes](docs/ARCHITECTURE.md) describe the native app and legacy PWA data paths.

## Maintainer checks

```sh
.venv/bin/python -m unittest -v test_server test_phone_audio
.venv/bin/python phone/test_termux.py
cd android && ./gradlew assembleDebug testDebugUnitTest lintRelease
```

The release uses a signing key outside the repository. Keep a protected backup of that key; updates must use the same key. Never publish the key or commit it to Git. Future product work is tracked in [ROADMAP.md](ROADMAP.md).

## Watch BlackYT in one minute

[Watch or download the historical 60-second portrait promo](https://github.com/ezzye/BlackYT/releases/download/v0.5.1/BlackYT-Promo-60s-Portrait.mp4) · [Watch the v0.6.0 update on YouTube Shorts](https://www.youtube.com/shorts/4gai98BGyOY) · [Save the single-file offline video page](https://github.com/ezzye/BlackYT/releases/download/v0.5.1/BlackYT-promo.html) · [Caption text](docs/BlackYT-promo-captions.srt)

<a href="https://github.com/ezzye/BlackYT/releases/download/v0.5.1/BlackYT-Promo-60s-Portrait.mp4"><img src="android/docs/images/blackyt-promo-poster.jpg" width="300" alt="Watch the BlackYT Android promo: feed your ears, fuel your curiosity"></a>

The animated film shows real BlackYT v0.5.1 app footage: creator search and Videos, saving an episode and resuming it from Library, editing Explore, and the queue/artwork swipe. Screen-off listening is illustrated after a real player shot. Audio streams directly from YT; the app is Android only. The 1080×1920 MP4 has burned-in English captions and is about 14.5 MB. The standalone HTML embeds the film, works offline and can be saved and attached as a file; system sharing depends on the browser. It is a video companion, not an offline music-download feature.

The demonstration uses public example content and a staged Library. Device status/navigation chrome and other apps are excluded; no private listening history or raw phone recordings are published. The promo contains synthetic ElevenLabs Jamie narration and an original instrumental bed, with no third-party song or episode audio. See [production notes and credits](docs/PROMO.md).

![Eight scenes from the BlackYT Android promo](android/docs/images/blackyt-promo-scenes.jpg)

## App preview

These v0.5.0 app-content renders show the native app with public example content.

| Home / Explore | Your Library |
| --- | --- |
| ![BlackYT Explore music, talks and podcasts](android/docs/images/blackyt-home-v0.5.0.png) | ![BlackYT Save episodes and resume later](android/docs/images/blackyt-library-v0.5.0.png) |
| Find a creator | Browse a creator’s videos |
| ![BlackYT Find a creator](android/docs/images/blackyt-creators-v0.5.0.png) | ![BlackYT Browse a creator’s videos](android/docs/images/blackyt-channel-v0.5.0.png) |
| Music search with artwork | Now Playing |
| ![BlackYT Music search with artwork](android/docs/images/blackyt-search-v0.5.0.png) | ![BlackYT Now Playing](android/docs/images/blackyt-player-v0.5.0.png) |
| Your queue | Shared links keep their starting point |
| ![BlackYT Your queue](android/docs/images/blackyt-queue-v0.5.0.png) | ![BlackYT Shared links keep their starting point](android/docs/images/blackyt-shared-v0.5.0.png) |
| Color icon | Themed icon |
| ![Color BlackYT icon](android/docs/images/blackyt-icon-color-v0.5.0.png) | ![Themed BlackYT icon](android/docs/images/blackyt-icon-themed-v0.5.0.png) |

App-only view renders from the Pixel’s installed v0.5.0 release; no system, lock-screen, private Library, personal listening history, or other-app content is included. Some own views were laid out while the display slept; these are interface renders, not full-device screenshots. YT thumbnail artwork belongs to its respective rights holders. The navigation and player layout use [Spotify’s mobile Now Playing flow](https://support.spotify.com/mv-en/article/now-playing/) as a design reference while retaining BlackYT’s mascot and identity.

Final v0.5.0 checks: **20 release unit tests and 14 phone instrumentation tests passed**; release lint had zero errors and 19 warnings. A complete 208.564-second song advanced naturally to the next queued track on mobile data. The full two-minute sample stayed locked/display asleep, and both conditions held at the next track. USB remained connected; playback was app-muted. See the versioned verification JSON for evidence and limits.
