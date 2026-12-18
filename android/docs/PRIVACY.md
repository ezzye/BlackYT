# Blackbird Radio Club privacy and playback

[Privacy statement shipped with BRC 0.8.2](../PRIVACY.md) · [Website summary](https://brc.streamit2.me/#privacy) · [Android manifest](../app/src/main/AndroidManifest.xml)

## What stays on the phone

BRC keeps your playlists, favourites, notes, saved tracks and episodes, recent searches, listening history, progress, filters, Explore topics and preferences on your device. There is no app account, cloud library, advertising SDK or analytics SDK. Recordings can contain sponsorships.

Uninstalling or clearing storage can remove the library. To update, leave the app installed and choose **Update**. To remove temporary audio, use **Journey buffer → Clear saved audio**. [Installation and updates](../../docs/INSTALL.md)

## Music Radar

- **BRC Find track** opens a chooser. Only choosing a station requests recent BBC credits. The BBC route works with notification access off.
- **Read player** is optional. Android requires notification access, a broad permission that may expose private notifications. BRC ignores their content and reads active media sessions locally when you tap the button. You can disable the permission from Android Settings. A possible title and artist are shown for review. No song is saved or searched automatically.

- **Find stations** sends online station searches, the name or genre choice and any country filter to Radio Browser. The built-in BBC station list is local.
- BBC schedules, series, episode and credit lookups send the requested station, dates or programme identifiers to BBC services. NTS receives the selected show or episode identifiers for archive and tracklist requests. Reopening a view may repeat a request.
- **＋ Playlist** sends the selected artist and song title to YouTube Music to find recordings. You choose which one to add. Notes and favourites stay on the phone. Starring a show in BRC does not subscribe you to it on the broadcaster’s service.
- **Live**, **Catch-up** and external links can open the broadcaster, Spotify or a browser. Their terms, cookies and sign-in rules apply. Use public links. BRC does not listen through the microphone.

## Search and listening

NewPipeExtractor runs on the phone. Search words, requested video and creator IDs, artwork, media information and audio requests go to YouTube or Google services. **Find more like these** can make several searches and load creator pages. Artwork and upcoming playback preparation may make requests before you tap Play. Providers may receive your IP address and device or app information.

BRC uses Android’s network, foreground media, wake and notification features to play audio and provide media controls. It requests no microphone permission. [How the app works](../../docs/ARCHITECTURE.md)

## Temporary journey cache

The private [Journey buffer](../../docs/JOURNEY-BUFFER.md) holds up to 256 MiB. Saved audio expires six hours after it is first stored and Android can clear it earlier. Preparation uses unmetered networks by default. If you enable mobile data, additional transfers can use your allowance. Choose **Off** to disable preparation and disk caching.

## Downloads and updates

Downloading the APK or refreshing a catalogue contacts the selected distributor’s hosting service. BRC has no built-in update downloader. If you accept a [Google Play Protect scan](https://support.google.com/googleplay/answer/2812853?hl=en-GB), Android sends app details to Google.

For privacy questions contact [blackyt@streamit2.me](mailto:blackyt@streamit2.me). Share the version and exact message. Leave out credentials, private playlists, notes, account details and temporary stream links.
