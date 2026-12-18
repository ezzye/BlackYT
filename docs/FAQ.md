# Blackbird Radio Club questions

[Install or update](INSTALL.md) · [Music Radar](MUSIC-RADAR.md) · [Troubleshooting](TROUBLESHOOTING.md) · [Website help](https://brc.streamit2.me/#help)

## Is this the app I used before?

Yes, if you installed the signed Android app called **BlackYT**. It is now **Blackbird Radio Club (BRC)**. The package ID `uk.blackyt.app` and signing identity are unchanged. Keep the installed app and choose **Update**. The old **BlackYT Phone** Chrome shortcut belongs to the [retired Termux project](LEGACY-PHONE.md). That shortcut has a separate library.

## Which file do I need?

Choose [Blackbird-Radio-Club-0.8.2.apk](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/Blackbird-Radio-Club-0.8.2.apk) for Android 8.0 or later. Unsigned Media Apps and GitHub offer the same signed file. You only need one copy. The HTML file is an illustrated manual. ZIP, bundle and tar archives contain source code. There’s no iPhone or iPad installer.

## Do I need an account, a computer or Developer options?

No. Download the APK on your phone. If Android asks which app may install it, allow only the browser or file manager you recognise and trust. Turn temporary access off when finished. That permission is separate from a security scan. BRC needs no login. A broadcaster can set its own sign-in requirements.

## What if Chrome or Play Protect warns me?

Keep Play Protect on. If Chrome says “File might be harmful”, cancel. If a scan can’t finish, stop and try later. If Android blocks or flags the file, don’t install it. [See the warnings and the dated scan result](INSTALL.md#chrome-and-play-protect). Open source makes inspection possible. It cannot guarantee the safety of every file or installation.

## Why is BRC outside Google Play?

Unsigned Media distributes the Android app directly, on GitHub and through its independent F-Droid repository. BRC uses NewPipeExtractor for YouTube search and audio, supports screen-off playback and temporarily caches audio. Google Play’s rules for streaming and downloads and YouTube’s own terms are separate from Play Protect’s security checks. We have no evidence that streaming volume triggered a warning. [Read about streaming and permissions](../DISCLAIMER.md).

## Will I get updates after installing from GitHub?

You can [add Unsigned Media Apps to F-Droid](INSTALL.md#f-droid-updates) without reinstalling BRC. Refresh and check **Versions**. The F-Droid client uses the independent repository. BRC has no in-app update downloader. For manual updates check [Unsigned Media Apps](https://apps.streamit2.me/blackbird-radio-club/) or [GitHub](https://github.com/ezzye/BlackYT/releases/latest), then choose **Update** when a newer version is available.

## Can I use the artist and song in the pull-down player?

Yes, if the playing app supplies them to Android. Add **BRC Find track** to Quick Settings. Tap the tile, then **Read player**, check the details and choose **＋ Playlist**. When only a show name appears, pick the BBC station and look at recent songs. [Illustrated walkthrough](MUSIC-RADAR.md#find-live-track)

## Do I have to give notification access?

BBC station lookup works with access off. **Read player** on Android 8.1 and later needs this optional permission. It can expose private notifications. BRC ignores their content and checks the active media sessions only on a tap. To turn it off, search Android Settings for notification access and choose BRC. [Privacy details](../android/docs/PRIVACY.md#music-radar)

## Can I add my own stations, shows and songs?

Yes. Use **Radar → ＋ Add** or share a public broadcaster link to BRC. Star a show to follow it in **Favourites**. Look for **Tracks** on a BBC or NTS episode. Tap **＋ Playlist**, check the recording and select a playlist. If the right version is missing, bookmark the credit. [Try the 1Xtra example](MUSIC-RADAR.md).

## Does BRC identify songs through the microphone?

No. Radar uses published credits or song details the playing app shares with Android. **Mark live** records a moment in a live broadcast. **Mark time** saves a replay position. BRC doesn’t record the programme or request microphone access.

## Can I listen to talks and interviews?

Use **Search → All videos** or **Creators → Videos**. Bookmark an episode to keep your place. Open a saved creator while online to see recent uploads. You can also share a supported YouTube link to BRC. Check the preview before playing it. A link can include a start time. BRC doesn’t offer RSS subscriptions or a podcast directory.

## What do filters and Explore do?

**Music** uses the available metadata, so some results can be missed. Switch to **All videos** to broaden a search. Include words keep matches for any listed word in the title or channel. Exclude words remove matching results. Under **Home → Explore → Edit**, add a topic and search phrase. Leave **Music results only** off for spoken videos. You can rename, reorder or remove your shortcuts.

## How do Play and Add differ?

Tap a result to start from that point in the displayed list. **Add** appends it to your queue. To make a playlist, select songs in Search and choose **Create playlist** or **Add selected**. In **Library**, **Play playlist** replaces the queue. **Add all to queue** keeps your current choices. **Find more like these** suggests up to 12 results for you to review.

## Can I use BRC without a signal?

An item with a green check is temporarily ready offline. A half circle means only part has arrived. A hollow circle means you need a connection. Dots mean BRC is checking. Long-press an icon for details. The [Journey buffer](JOURNEY-BUFFER.md) holds up to 256 MiB, with a six-hour limit per item. Android can clear it sooner. Saving a playlist does not store a permanent copy of its audio.

## What does the app keep?

Playlists, notes, saved finds, favourites, history and progress live on the device. Clearing storage or uninstalling can remove them. **Journey buffer → Clear saved audio** removes temporary audio and keeps your library. Online searches, artwork and playback contact external services. [Read the privacy notice](../android/PRIVACY.md).

## Why did playback stop or use a different language?

A recording can become restricted or unavailable. BRC prefers original audio when the source identifies it. If the expected version is missing, check the recording and try another available version. For a stalled track, try **Retry current song**. See [search and playback help](TROUBLESHOOTING.md#search-and-playback).
