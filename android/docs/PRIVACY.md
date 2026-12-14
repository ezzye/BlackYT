# Ads, privacy and playback preparation

BlackYT's native Android app plays content audio through Android Media3, using stream addresses extracted on the device. It does not run the YT embedded advertising player, insert its own advertising placements, or include an advertising or analytics SDK in the inspected source and release dependency metadata.

This is not a guarantee that every stream will always be free of advertising. Creator-recorded sponsorships and promotional messages are part of the content and can remain. There is no SponsorBlock integration. Upstream delivery can change.

## What leaves the phone

Search phrases, video/creator lookups, artwork requests and audio requests go directly to YT/Google services. Those services can receive the device's public IP address, queries, requested video/channel identifiers and request metadata. Public thumbnails use the allowed YT/Google image CDN families; audio streams use HTTPS Googlevideo hosts. BlackYT is not an anonymity service or privacy relay. No BlackYT account or cloud proxy is required.

## What BlackYT stores

Saved episodes and creators, resume progress, recent searches, listening history, filters and Explore topics are stored in app-private local preferences. There is no app-operated cloud sync or analytics upload. The application sets `allowBackup=false` and disallows cleartext traffic. These controls do not promise protection against every OS backup/transfer behaviour, compromised device, system service, or forensic access. Uninstalling or clearing app storage removes local saves.

Debug builds may write bounded local diagnostic files. Release diagnostic-file writing is disabled. In v0.6.0, playback-state logging that includes video identifiers is debug-only. No signed stream URLs should be printed or submitted in bug reports.

## v0.6.0: playlists, suggestions and preparation

Named playlists and their saved video metadata are stored locally on the device. **Play playlist** explicitly replaces the current queue; **Add all** appends playlist items and preserves current playback. Library and playlist data do not sync to an account or cloud. Suggestions are opt-in: **Find more like these** can use up to two creator pages and two searches and returns at most 12 items. The label **New to this playlist** is not a verified upload date. BlackYT never adds suggestions automatically.

Playback preparation targets the next two queued items and the first visible item. When stable format identity exists, it may retain a per-item prefix of at most 384 KiB in an on-device least-recently-used cache capped at 32 MiB. It prepares a bounded opening chunk, rather than providing an offline download library; very short clips can fit entirely within that cap. Preparation is off, unmetered by default, or allowed on Wi-Fi and mobile data; no more than eight items per minute are prepared. Turning it off cancels pending work and clears the cache asynchronously. Unknown identity or cache failure falls back to direct playback. Audio streams directly from YT to the device; the phone requests it over HTTPS. Instant starts and Spotify feature parity are not promised.

Existing search filters are still checked on playback, and original-track handling remains. A changed source format can require tapping **Retry current song**. Preparation issues should not be described as offline playback or guaranteed speed improvements.

## Validation status

The signed v0.6.0 versionCode 60 APK was installed and checked on a USB-connected Pixel with app data preserved; the owner confirmed audible playback. The live check covered search, playlist creation, optional suggestions, queue additions and appending, and full-player next/previous gestures. Four instrumentation checks passed, including natural progression after a 247.873-second sample while locked with the screen off over Wi-Fi. All 41 JVM unit tests pass and release lint has zero errors and 19 warnings. No mobile-data validation is claimed. This is a bounded device check, not a claim that every source, network, or Android device works.

Contact: blackyt@streamit2.me · Unsigned Media Ltd.


## v0.7.0-rc1 temporary journey cache

The test update replaces the opening-only cache with a 256 MiB private on-device cache and absolute six-hour per-stream lifetime. Expired ranges are not served; cleanup occurs while the app is active or on its next start. Played bytes are saved; optional preparation covers up to two queued items (about20minutes/24MiB each) and one visible prefix. Upcoming preparation stays unmetered-only by default; mobile data is opt-in. Descriptors bind video/rules/audio identity without retaining signed URLs. Off or Clear saved audio removes saved bytes, not playlists. Physical Pixel validation is pending; see ../../docs/JOURNEY-BUFFER.md.

## Music Radar in the 0.8.0 test build

Music Radar keeps stations, favourite station IDs, favourite show names and links, layout preferences, show pages, tracklist links, saved finds, timestamps and notes in app-private preferences. Programme picks, the BBC station index and artwork ship with the app. Searches within these and the personal collection run locally. Pasting or sharing a station page or a selected artist and title presents a draft locally. BlackYT does not access the microphone, record radio or rebroadcast it. A live mark is the time of the tap. A catch-up offset can come from a BBC music credit or be entered by the listener.

An explicit online station search sends the typed term, name or genre choice and optional UK filter over HTTPS to [Radio Browser](https://api.radio-browser.info/) along with the app version and standard network information. Typing alone does not send searches. BlackYT requests directory metadata, ignores stream playback addresses, and does not probe result websites. Results are not saved until you add a station. The optional Google search link opens a web search for the term and radio-related keywords, including UK when selected. These actions do not send your local station list, favourites or finds.

When you open a BBC schedule or select a different day, BlackYT requests programme listings from [the BBC schedule service](https://rms.api.bbc.co.uk/v2/broadcasts/schedules/bbc_1xtra/2026-12-14). Each HTTPS request includes a BBC service identifier, date, app version and normal network information. The seven-day view requests up to seven days for the chosen station. Restoring an open schedule can reload it. BlackYT reuses recent listings in memory for up to five minutes while the schedule is open. No BBC account is connected. Searches within those listings run on the phone. BlackYT sends no typed presenter name, personal station list or star action with the schedule request. The optional **Search Google for shows** link sends the typed search and radio-related terms to Google when opened.

Opening a BBC series or episode requests public metadata from rms.api.bbc.co.uk by series, page or recording identifier. When a replay has no credits or only the episode link is known, BlackYT can request the corresponding episode identifier from www.bbc.co.uk to look up the original broadcast. These requests include the app version and standard network information. Filters for dates, artists and titles run locally. Restoring an open page can reload its listings.

Opening an NTS archive page in Radar requests the selected show's episodes or an individual episode and its tracklist from www.nts.live over HTTPS. NTS receives the public show and episode identifiers or page position, app version and standard network information. BlackYT uses public archive credits. It ignores audio sources, third-party IDs and supporter timings. Restoring the page can reload these listings. No search term, playlist or private note goes to the broadcaster.

**＋ Playlist** looks up only the selected artist and title using the existing YouTube Music search. BlackYT can try those words in reverse order if there is no close result. Restoring an unfinished lookup or choosing **Try again** can repeat it. While you stay in Radar, BlackYT can reuse up to 40 recording choices in memory. The lookup does not add to search history or send playlist names, notes or the rest of the tracklist. Choosing a playlist saves the selected public video ID and metadata on the phone. No provider account is changed and the lookup does not start playback. A bookmark in **Saved finds** can be made without this lookup.

A show star keeps a local copy of the programme name, station name, page and whether it is an individual episode. It does not subscribe you in BBC Sounds. Removing the original station or show keeps these bookmarks. Tap the filled star in **Favourites** to remove one.

Opening a page hands its URL to the browser or matching app. The destination can see normal browsing information and may use its own cookies or account. Use public links and avoid URLs that contain private access tokens. **Find in BlackYT** sends artist and title through the existing YT search. **Spotify** sends those terms to Spotify through a web search link. Neither action sends personal notes. Removing a station or show keeps existing finds and their original links. Remove unwanted finds separately in Saved finds.
