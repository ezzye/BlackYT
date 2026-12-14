# BlackYT for Android

**Android only (Android 8.0 or newer). An iOS app for iPhone and iPad is planned for later; no release date yet.**

BlackYT is an Android-only app for finding and playing music and spoken videos available through YT. It extracts stream URLs on the phone with NewPipe Extractor and plays them through AndroidX Media3. It requires Android 8.0 or newer. iPhone and iPad support is planned for later with no release date. The app label is **BlackYT**; normal playback needs no Termux, Chrome, local server, Mac, account, or cloud relay.

## Public release

[Download BlackYT.apk](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) · [Public v0.8.0 release](https://github.com/ezzye/BlackYT/releases/tag/v0.8.0) · [Install or update](../docs/INSTALL.md) · [Offline guide](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT-Android-Guide.html)

The signed Android release uses package `uk.blackyt.app`, version `0.8.0-native` (code 79). See [release checks and build notes](docs/RELEASE.md) for its checksum, signing certificate and source. [FAQ](../docs/FAQ.md) and [troubleshooting](../docs/TROUBLESHOOTING.md) cover installation and playback.

The old Chrome PWA home-screen app was labelled **BlackYT Phone** and belongs to the separate legacy v0.2.0 Termux setup. The native APK does not need that installation.

## Music Radar

Find **Radar** between Search and Library. Live and catch-up links open the broadcaster. See [which requests leave your phone](docs/PRIVACY.md#music-radar).

### Find and organise stations

- For Radio 6 Music, choose **Radar → Find stations → BBC Sounds**, type **6 Music**, then tap **＋ Add**. Add any other choices and tap **Done**. The shortcut **＋ Add → BBC Sounds** reaches the same chooser. Tap the station name to preview it in BBC Sounds or the browser.
- Filter the BBC list by **UK-wide**, **Nations** or **Local**. Tap a selected filter again to clear it. The [BBC Sounds station guide](https://www.bbc.co.uk/sounds/stations) supplied 71 live page and schedule pairs on 14 December 2026. The chooser works offline. Opening a player needs internet and may require sign-in. Some services are part-time.
- Type a station, show, place or genre under **All** to filter your own entries and the bundled BBC stations. Select a match to open its card or scroll directly to the matching show. The same filter helps when attaching a new show to a long station list.
- Choose **Internet** and **Name** or **Genre**. For example, choose **Genre**, switch on **UK only**, enter **UK garage** and tap **Search online**. Under **All**, you can also tap **By station name** or **By genre** after typing. [Radio Browser](https://api.radio-browser.info/) supplies community listings. BlackYT keeps HTTPS homepage candidates with a passing directory check and skips direct stream addresses. Check the domain and tap the name to try the page. **＋ Add** opens an editable preview. The directory cannot guarantee the website or player works.
- If a station is missing, use **Search Google instead** and share its website back to BlackYT, or enter the web address yourself.
- Tap a station’s **☆** to favourite it. Open **★ Favourites** to see your shows and stations, and **Stations** to return. Radar switches to a compact list at seven stations unless you chose a layout manually. Tap a station name to expand it, or use the layout button next to **Find shows** to switch back to cards. Your stars and manual view choice survive a restart.

### Browse schedules and favourite individual shows

- If you have added **BBC Radio 1Xtra**, tap **Schedule** on its card. In compact view, tap the calendar icon or expand the station. **Add show → BBC Radio 1Xtra → Browse schedule** also works. Use **Enter show link** if you have your own page.
- To skip adding a station, use **Radar → Find shows**, type **1Xtra** and tap the station. Browse the [1Xtra schedule](https://www.bbc.co.uk/sounds/schedules/bbc_1xtra) in UK time. Use the arrows or tap the date to choose a day up to a week either side of today.
- Try **7 days** and type **DJ Target**. This view groups repeats into one result per show, from today through the next six days. From **Find shows**, you can also type a presenter and select a saved BBC station to search its week.
- Tap **☆** to save the programme. Open **★ Favourites** and tap its name for the BBC episode list, such as [DJ Target](https://www.bbc.co.uk/sounds/brand/b0071ryj). If the BBC supplies only an episode, the star saves that episode. A filled star removes the bookmark. This leaves any manually added show intact.
- In the day view, **Episodes** opens the series. Tap a **Tracklist** row to see credits for that replay. **Live** and **Details** open the broadcaster’s page. A star always saves the show when a series page exists. Some services are part-time and availability changes. If the listing fails, use **Try again** or **BBC Sounds ↗**. Opening a schedule needs internet. Your favourite links stay on the phone.
- Use **Find shows** to star an existing show on any station. Rinse FM, NTS and Worldwide FM have links to their own web schedules. For other shows, use the optional **Search Google for shows** link, share a series page to BlackYT and choose **Favourite show**. Check the page and name, then tap **Add to favourites**. Use **Add show** if you want the show on a station card. Shared BBC daily schedule pages also offer a direct route to browse that station.
- Favourite show links are independent bookmarks. They survive edits and removal of a station or show. Tap the filled star to remove an old link if you replace it. When the list grows beyond five shows and you have starred stations too, tap **Favourite shows** to collapse that section.

### Turn a radio credit into a playlist track

1. Try **Radar → Find shows → BBC Radio 1Xtra → 7 days**. Filter for **DJ Target**, then tap the show. A saved show in **★ Favourites** opens the same screen. You can also share a BBC Sounds or NTS series or episode page to BlackYT and choose **Browse episodes** or **View tracklist**.
2. Choose an episode, such as [Double Embargo!](https://www.bbc.co.uk/programmes/m0034yss) while it is available. You can filter the current page by title or date and browse older pages. Inside the tracklist, filter by artist or song. The times are positions in the episode where supplied. **BBC Sounds ↗** opens the broadcaster’s player.
3. Tap **＋ Playlist** beside a credit. BlackYT looks up that artist and title in YouTube Music. Check the recording title, artist or channel, duration and any warnings. Choose a version if there is a choice. A recording can differ from a broadcast edit, even when its description matches.
4. Tap **＋ Add** beside a playlist or **＋ New playlist → Create and add**. Find the result in **Library**. The same video ID can appear only once per playlist. Each playlist holds up to 200 recordings, with 50 playlists on the phone.
5. The bookmark saves the credit, episode and any listed time in **Saved finds**. You can come back to it if you cannot find the right mix. Tap **Tracklist** in a BBC or NTS find to reopen the episode. If a programme has no music credits, **Save episode** keeps the link. **＋ Playlist** also works on dated station picks and saved finds with an artist and title.

For NTS use **Browse episodes** on the station card, open a favourite show, or try **Track picks → Full tracklist** for [Ruby Savage](https://www.nts.live/shows/ruby-savage/episodes/ruby-savage-13th-september-2026). NTS provides public credits in archive order. Open **NTS ↗** to listen and for supporter timestamps. You can also add [UK Garage Evolutions](https://www.nts.live/shows/uk-garage-evolutions) from **Suggestions & removed stations**.

Some programmes have no music credits. If a BBC replay has none, Radar checks the original broadcast for that same episode. The label **Original broadcast** warns that replay timings may differ. Check the BBC programme page for omissions. Availability and listed tracks can change. Other stations retain their own catch-up and tracklist links.

### Listen and save

- Start with **Interplanetary Criminal** on Rinse FM, **Radiant Life with Ruby Savage** on NTS, **Gilles Peterson** on Worldwide FM and **Unsigned Radio** on Streamit2.me. **Live** opens that station’s current output. **Catch-up** opens the selected series. Start the player on the provider’s site.
- Use **Radar → ＋ Add → Add station** with a name and a station page. Use **Add show**, pick a station or **New station and show**, and enter the series name and page. Only have a show link? Leave both station fields empty and BlackYT will display its domain. A show can have its own tracklist URL. Share a single HTTPS page from a browser to BlackYT to prefill these forms. Always check the address before saving.
- Use **⋮** on a card to add another show, edit names and links, move the station to the top or remove it. Use **Make first show** on another show to feature it on the card. Removing a station keeps your finds. **Suggestions & removed stations** offers starter choices, Mi-Soul and the NTS archive show UK Garage Evolutions.
- Tap a dated **Track picks** row, then **Save track**. These are small editorial selections from named episodes. Use **Full tracklist** for the provider’s list. Where you can select text, share one **Artist – Title** pair (or two lines) to BlackYT. Check the order in the editable preview and confirm to save. For live radio use **Mark live**, then **Saved finds → Add details** to enter a channel, song title or clue. For catch-up choose **Mark time** and enter the position in the external player. No microphone or audio recognition is used.
- On Unsigned Radio, share an individual song to BlackYT or paste its track link. Keep the original link in **Saved finds**. **Find in BlackYT** starts a search. **Spotify** opens a Spotify search. Check the version before adding a result to a playlist. BlackYT never writes to a Spotify account.
- Open **Library → Music Radar · Saved finds** to return later. Station pages and searches need connectivity. Saved links and notes remain available offline. Up to 100 stations, 50 manual shows per station, 500 favourite shows and 500 finds are stored locally.

## Home, search, and listen

1. Bottom navigation switches between **Home**, **Search**, **Radar**, **Library**, and **Queue**. Home has **Jump back in** and editable Explore topics. Search offers **Music**, **All videos**, and **Creators**. All videos includes spoken videos; creator pages show and page through available videos. Share or open supported YT links in BlackYT to preview before playback; shared timestamps are retained.
2. Recent-play history stores public track metadata and original artwork references locally; **Home → More (⋮) → Clear listening history** removes it. The last eight search phrases are stored locally and can also be cleared. Version 0.6.0 adds named playlists and optional suggestions; suggestions are never added automatically.
3. Search with the compact search field, its action button, or the keyboard Search/Enter action. Paste a YT link or enter a phrase. Choose **Music**, **All videos**, or **Creators**; open **Filters** for optional include-any and exclude-any terms in video search. Music classification depends on YT metadata and is not guaranteed. BlackYT does not automatically classify videos as podcasts and does not provide RSS or subscription features.
4. Use **Load more** for further pages, up to 200 matches. Tap a result to play it immediately. **Add** appends it to the FIFO queue. Queue items can be removed.
5. A miniplayer appears above the bottom navigation only when a track is current. Tap it to open full **Now Playing**. Back returns to the previous screen. The full player has seeking, Previous, Play/Pause, Next, Queue, and **More**; More includes Stop and Retry current song. Track starts and button presses have immediate visual feedback. Swipe artwork or the miniplayer left for next and right for previous; short vertical drags do not change tracks. The queue does not wrap at either end.

Tap a row in a playlist, search results, creator videos, suggestions, saved episodes or history to start the displayed list at that item. Playback continues through the loaded list and stops at its end; load more results before selecting a row to include them. Add still appends to the queue. A saved episode resumes its position and a shared link keeps its timestamp. Pause and Stop remain in control. When offline, BlackYT skips missing or partial items to the next fully cached, unexpired item in the same queue; if none is ready, it waits for a connection. The queue stays intact. No setting is needed.

The queue lasts only for the current app session. The Library stores saved episode metadata, progress, and creators on the phone. Episodes with 30 seconds or less remaining resume from the beginning; saved creators fetch their latest videos when opened. Library data and Explore edits do not sync to an account or cloud, and the Library stores metadata rather than audio; Journey buffer temporarily caches audio separately. Audio streams directly from YT to the phone over HTTPS through YT's Googlevideo stream host; BlackYT does not relay it.

## v0.6.0 features

Select results in Search, tap rows or **Select all**, then choose **Create playlist** or **Add selected**. Add selected opens a chooser for existing playlists. Each result also has a playlist button. Named playlists appear in Library and are stored locally. **Play playlist** explicitly replaces the current queue; **Add all** appends tracks while preserving current playback.

Optional **Find more like these** suggestions use at most two creator pages and two searches, capped at 12 results. The label **New to this playlist** does not verify upload dates. Suggestions are never added automatically. Filters and original-track selection are preserved; if the source format changes, **Retry current song** may be needed.

In v0.6.0, playback preparation targeted the next two queued items and first visible result. That version could prepare a per-item prefix of at most 384 KiB when stable format identity exists, used a 32 MiB on-device LRU cache, and was rate-limited to eight items per minute. Its options were Off, Unmetered connections (default), or Wi-Fi and mobile data. Turning it off cancelled work and asynchronously cleared the cache. Unknown identity or cache failure fell back to direct streaming. Audio still streams directly from YT to the phone; this is not an offline download library, and instant starts or Spotify parity are not promised. Very short clips can fit within the byte cap.

The signed v0.6.0 versionCode 60 APK was installed and checked on a USB-connected Pixel with app data preserved. The owner confirmed audible playback. The check covered fresh U2 search, creating a playlist from two results, optional suggestions added to the playlist, adding one suggestion and then three more to the queue, appending a playlist while preserving six queued items, and next/previous swipes in the full player. Four instrumentation checks passed: two playlist-store tests, one read-only prefix-cache evidence test (one 393,216-byte file), and one natural-end playback test (247.873 seconds) that auto-advanced while locked with the screen off over Wi-Fi. All 41 JVM unit tests pass; release lint has zero errors and 19 warnings. No mobile-data validation is claimed for v0.6.0. See [versioned verification evidence](docs/verification-v0.6.0.json).

## Recovery

- **No search results:** check the phone's internet connection, try the song title or artist, choose **All videos**, and clear or broaden include/exclude words.
- **Playback stops or reports a stream error:** check the connection, then tap **Retry current song**. This requests a fresh stream URL from the phone.
- **A YT link does not play:** verify it opens in the YT app or site, then paste its full URL into BlackYT's search box. Some videos may be unavailable to the extractor, including age-restricted or otherwise restricted videos; successful playback is not guaranteed.
- **App cannot update over an installed copy:** updates must be signed with the same release key. A differently signed APK cannot replace the existing installation in place. Do not uninstall if you need app state before you have checked your backup plan.
- **Release link shows 404:** check the release URL and try again later if publication is still pending. The source repository is public; no GitHub sign-in is required for published release assets.

## Release verification

See the [v0.8.0 checks and limits](docs/verification-v0.8.0.json). For problems with a station, send the public station or episode URL and the action you tried. Keep your playlist, account and device details private.

### Earlier v0.5.0 validation

Twenty debug unit tests passed. The v0.5.0 phone journey passed Share preview without autoplay, 205-second timestamp playback, Library resume after activity recreation, creator search/video paging/save/reopen, Explore add/edit and All videos launch, and 35 seconds of muted playback with the activity finished and screen locked/off. See [verification details](docs/verification-v0.5.0.json) for final automated results. Release-unit and lint results are recorded there when final checks complete; this paragraph does not infer those results. Other devices and audible acceptance are not established by these checks.

## Build from source

Source is licensed under GPL-3.0-or-later; see [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE). The Android package includes the GPL-3.0 text at `app/src/main/assets/LICENSE-GPL-3.0.txt`. Upstream references: [NewPipe Extractor v0.26.5](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.26.5) and [Media3 background playback](https://developer.android.com/media/media3/session/background-playback).

Use Java 17, Android SDK Platform 36 and Android Build Tools 35.0.0. Set `ANDROID_HOME` to your SDK directory. The wrapper supplies Gradle 8.13 and the project pins Android Gradle Plugin 8.13.2. The first build needs internet. For the released sources, start with a fresh checkout.

```sh
git clone --depth 1 --branch v0.8.0 https://github.com/ezzye/BlackYT.git
cd BlackYT/android
```

From the `android` directory run the following commands. On Windows use `gradlew.bat` in place of `./gradlew`.

```sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintRelease
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Use a separate test device or emulator. A locally signed build with the same package name cannot replace the official app signed by a different key. Keep your existing installation and data.

For local signing, the build reads a private file at `../.local/android-signing.properties`. Its format is shown below.

```properties
storeFile=/absolute/path/to/keystore.jks
storePassword=...
keyAlias=...
keyPassword=...
```

The properties file and keystore are private secrets. Never commit or publish them. Without the file, debug builds use Android's standard debug key and release builds are unsigned. Updates require the same signing key as the installed APK. Keep a protected backup of the release keystore and its passwords in the owner's secure credential storage, with a second encrypted backup in an access-controlled private location. Verify that the backup can be retrieved before relying on it. Do not put the key, passwords, or backup details in this repository, release assets, or the HTML guide.

## Optional connected-device checks

Local debug unit tests run without a phone. The opt-in instrumentation tests use real public YT search and thumbnail requests and stream audio, so a connected Android phone and internet/data allowance are needed:

```sh
./gradlew connectedDebugAndroidTest
```

These checks replace and clear BlackYT's in-memory queue. The playback check mutes only BlackYT, samples two minutes and lets the first song finish naturally before checking automatic movement to the next queued song, then stops and clears playback before restoring app volume. It does not change global media volume or bypass the screen lock. The UI check also mutes BlackYT before invoking its controls and renders only the app's content, including when the phone is already locked. It verifies Home/Search/Queue navigation, search submission, result artwork, Load more, the full player and registered modern Back callback, listening history, Music learning search, Add/Remove, and Clear results. Real search results can change; unavailable upstream content or network restrictions can fail these checks.

The transport tests also simulate a 403: they verify exactly one fresh resolution, preserved byte ranges and request fields, and propagation of a second refusal. Live UI tests preflight up to six public candidates so an unavailable duplicate upload does not determine the UI result; ordinary app results are still subject to source availability.

For a screen-off check, lock the phone normally before running the playback test and add the runner argument `expect_screen_off=true`. This requires the test to observe both the existing lock and the display off. A silent automated pass does not establish audible quality, everyday touch usability, or support for every phone.

Final v0.5.0 checks: **20 release unit tests and 14 phone instrumentation tests passed**; release lint had zero errors and 19 warnings. A complete 208.564-second song advanced naturally to the next queued track on mobile data. The full two-minute sample stayed locked/display asleep, and both conditions held at the next track. USB remained connected; playback was app-muted. See the versioned verification JSON for evidence and limits.


## Journey buffer

BlackYT includes a six-hour bounded audio cache and stronger rebuffering. See the [journey-buffer guide](../docs/JOURNEY-BUFFER.md) for installation, network/data controls, limits and the pending Pixel test.
