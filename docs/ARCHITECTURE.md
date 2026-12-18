# How Blackbird Radio Club works

BRC 0.8.2 is a native Android app. It runs on the phone. The [Android source](../android/) includes the user interface, Music Radar, playback service and local storage. The [product website](../website/) and [independent store](https://apps.streamit2.me/) distribute instructions, source and the app.

```mermaid
flowchart LR
  UI[BRC on Android] --> R[Music Radar]
  R -->|online station search| RB[Radio Browser]
  R -->|schedules and recent credits| BBC[BBC]
  T[Quick Settings tile] -->|open chooser| R
  R -->|Read player with access| M[Android media sessions]
  R -->|episodes and credits| NTS[NTS]
  R -->|Live or Catch-up| EX[Browser or broadcaster app]
  R -->|selected artist and title| NP[NewPipeExtractor]
  R -->|confirmed recording| PL[Local playlist]
  UI -->|search or creator| NP
  UI -->|queue| S[Media3 PlaybackService]
  S -->|resolve audio| NP
  NP -->|metadata| YT[YouTube]
  S -->|audio| GV[Google video servers]
  S --> C[Temporary journey cache]
  S --> OS[Android media controls]
```

## Music Radar

The on-device directory includes BBC stations. Online station searches contact Radio Browser. The [schedule client](../android/app/src/main/java/uk/blackyt/app/BbcScheduleClient.java) requests programme listings. Opening a show or episode can request further credits. The station’s own player handles broadcasts.

A listener can bookmark a track, save an episode or mark a moment. **＋ Playlist** searches for a recording using the selected artist and title. The listener confirms a version before BRC adds its video ID and metadata to a local playlist. [Walkthrough](MUSIC-RADAR.md) · [Data flows](../android/docs/PRIVACY.md#music-radar)

### Live track lookup

[RadioTrackTile](../android/app/src/main/java/uk/blackyt/app/RadioTrackTile.java) opens [LiveRadio](../android/app/src/main/java/uk/blackyt/app/LiveRadio.java) without reading a session. [BbcRecent](../android/app/src/main/java/uk/blackyt/app/BbcRecent.java) requests up to ten recent entries for a station in the directory and removes duplicate credits. Only the first explicitly marked music item from a fresh response can get the current label. The player may be behind that snapshot.

The optional [Read player action](../android/app/src/main/java/uk/blackyt/app/RadioPlayer.java) queries Android media sessions after the user enables notification access. It ignores BRC, paused sessions, ambiguous simultaneous players, date labels and rewind messages. [The listener](../android/app/src/main/java/uk/blackyt/app/RadioPlayerAccess.java) has no notification callbacks. A tentative credit stays local until you choose an action. **＋ Playlist** starts the recording search. **Save find** keeps the credit locally.

## Search, Library and queue

[NewPipeExtractor v0.26.5](https://github.com/TeamNewPipe/NewPipeExtractor/tree/v0.26.5) runs on the phone. **Music**, **All videos** and **Creators** use provider metadata. Include words keep a result if any term matches the title or channel. Exclude words remove matches. Shared video links can carry a start time. Incoming links open a preview before playback.

The Library holds local metadata, playlists, episodes, progress and creators. An episode with 30 seconds or less remaining starts again from the beginning. Saved creator pages fetch recent videos when opened. Explore topics are editable searches. The queue is session state. [Selecting a row](AUTO-CONTINUATION.md) starts the displayed collection from that point. **Add** appends to the queue.

## Playback

[Media3](https://developer.android.com/media/media3/session/background-playback) 1.9.3 plays progressive audio in a foreground service. Its media session connects the player, notification and lock-screen controls. Requests go directly from the phone to provider hosts. BRC has no cloud audio relay.

On an HTTP 403, the player can resolve a fresh stream address and retry the same byte-range request once. Further refusals remain errors. Signed stream addresses are kept out of saved Library metadata. Availability depends on provider responses and restrictions.

The [Journey buffer](JOURNEY-BUFFER.md) stores audio temporarily, subject to a 256 MiB limit and six-hour per-item expiry. Where possible, it prepares two upcoming items. Readiness checks distinguish complete files from partial buffers. [Cache recovery](PLAYBACK-CACHE-REPAIR.md) covers format changes and stale bindings.

## Native build and evidence

The Android project uses Java 17, SDK 36, Build Tools 35.0.0, Android Gradle Plugin 8.13.2 and Gradle 8.13. The release task builds an unsigned APK. Signing takes place separately. The source revision recorded in the store APK remains in GitHub’s history. Follow the [reproduction instructions](../android/docs/RELEASE.md#reproduce-the-store-build) for a byte comparison.

[0.8.2 checks](../android/docs/verification-v0.8.2.json) · [Release history](HISTORY.md) · [Android licence](../android/LICENSE) · [Notices](../android/NOTICE)

## Legacy Termux and Chrome PWA

The [v0.2.0 prototype](LEGACY-PHONE.md) uses Python in Termux and a Chrome web app labelled **BlackYT Phone**. Its loopback server and legacy development environment in `server.py`, `public/` and `phone/` remain separate from BRC. They are unnecessary for Android installation, playback and updates. Their historical results apply only to the prototype.
