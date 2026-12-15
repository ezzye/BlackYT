# Blackbird Radio Club release history

[Current installer](INSTALL.md) · [All GitHub releases](https://github.com/ezzye/BlackYT/releases) · [Check build 80](../android/docs/RELEASE.md)

## 0.8.1 · Blackbird Radio Club

BlackYT became **Blackbird Radio Club (BRC)**. The name and Home screen changed. **About** includes privacy and source information. Android keeps the package ID, signer and local library. Unsigned Media Apps and GitHub distribute the same build 80. [Music Radar](MUSIC-RADAR.md) remains the discovery tab.

### What was checked

- The original Git revision, standalone source archive, signed F-Droid indexes, package, digest and Android signing certificate were checked against the public store. Building the original revision reproduced the expected unsigned output. Comparing it with the store signature reconstructed the same signed bytes.
- On 14 December 2026, a Pixel 10 Pro XL running Android 17 updated from the previous GitHub build 79 to 80 over USB. The installed APK matched the store. Later the F-Droid client on the Pixel recognised 80 as installed and suggested. There was no newer version to install.
- A separate Android 16 emulator tested a fresh install through the independent F-Droid repository and an update from 79 to 80 with a saved playlist. [Chrome and Play Protect](INSTALL.md#chrome-and-play-protect) were observed in separate tests.

[0.8.1 verification record](../android/docs/verification-v0.8.1.json) · [Source and checksums](https://apps.streamit2.me/source/)

## Earlier releases under the BlackYT name

These records describe earlier software. For current installation instructions use [the BRC guide](INSTALL.md).

| Version | What changed | Evidence |
| --- | --- | --- |
| 0.8.0 · build 79 | Music Radar, station searches, favourite shows, BBC schedules and tracklist-to-playlist matching | [Checks](../android/docs/verification-v0.8.0.json) |
| 0.7.0-rc5 | Tapping an item continues through its collection. Offline playback can skip to a complete cached item. | [Queue tests](AUTO-CONTINUATION.md) |
| 0.7.0-rc4 | Recovery from a conflicting temporary audio format and improved end-of-file handling | [Cache checks](PLAYBACK-CACHE-REPAIR.md) |
| 0.7.0-rc1 to rc3 | Temporary journey preparation, weak-signal recovery and compact readiness indicators | [Journey tests](JOURNEY-BUFFER.md) |
| 0.6.0 | Named playlists, suggestions and playback preparation | [Checks](../android/docs/verification-v0.6.0.json) |
| 0.5.1 | Preference for the original audio track when available | [Checks](../android/docs/verification-v0.5.1.json) · [Film credits](PROMO.md) |
| 0.5.0 | Shared links, timestamps, creators, Library resume and editable Explore topics | [Checks](../android/docs/verification-v0.5.0.json) |
| 0.4.2 | Earlier Android interface, search and queue work | [Checks](../android/docs/verification-v0.4.2.json) |
| 0.2.0 | Termux and Chrome prototype with its own shortcut and local data | [Archive](LEGACY-PHONE.md) |
