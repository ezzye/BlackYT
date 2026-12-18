# Blackbird Radio Club (BRC)

Unsigned Media Ltd develops this independent Android app to help listeners find music across radio shows, save discoveries and create playlists. The Android project was previously named [BlackYT](https://github.com/ezzye/BlackYT). It keeps the original package ID `uk.blackyt.app` so the same signing key can update existing installations and retain playlists. Music Radar is the discovery tab.

[Install or update](https://apps.streamit2.me/blackbird-radio-club/) · [Source and checksums](https://apps.streamit2.me/source/) · [Privacy](PRIVACY.md) · [GPLv3 or later](LICENSE)

## Find a song while the radio plays

With BBC Sounds playing, open **Radar → Find live track**. Choose the station and check recent credits. Pick **＋ Playlist** to look up a recording, check the version and tap **＋ Add** next to your playlist. **Save find** keeps the credit for later. Live listings can be delayed. If you rewound the programme, look further down the list.

To put **BRC Find track** in the pull-down panel, scroll to **Add to Quick Settings** on Android 13 or later and confirm. You can also edit Quick Settings and add the tile there.

**Read player** is optional on Android 8.1 or newer. It needs Android notification access, which can expose private notifications. BRC ignores notification content. It checks active media sessions on request. Review the suggested artist and title or swap them. When the player shows just a programme or a presenter, use the station list. BBC station lookup works with notification access off.

## Build 0.8.2

Use a JDK 17 environment, Android SDK Platform 36 and Build Tools 35.0.0. Set `ANDROID_HOME` to the SDK directory. The wrapper pins Gradle 8.13 and its checksum. Gradle retrieves dependencies from the repositories in settings.gradle. No signing key or API key is needed to compile.

```sh
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleRelease
```

The unsigned release APK is in `app/build/outputs/apk/release/`. The store signs separately. Verify the labelled source revision and compare the unsigned result against the signed package with F-Droid's reproducible-build check. Android accepts updates signed by the same app key with a suitable version code. Keep your existing app installed when upgrading. Clearing app storage removes your library.

For development use a test profile or emulator with no existing installation. Never replace a production library with a debug build. Run `./gradlew :app:assembleDebug :app:assembleDebugAndroidTest` to build the instrumentation packages. Tests that contact broadcasters or YouTube depend on current provider responses.

## What this release contains

This is a standalone source distribution of the native Android component. Its starting point was BlackYT commit `27196c52fb53b78bedf7b3b4f46b70464de4927e` with the 0.8.0 release identity. The 0.8.2 release adds live radio discovery and a Quick Settings shortcut to the BRC app. Older web and phone prototypes are not part of this app.

The music search and playback path uses NewPipeExtractor on the phone to request YouTube content. The app uses Media3 for audio and a bounded temporary journey cache. Radio stations open through their own pages. See NOTICE and PRIVACY.md. Use only material and services that you have permission to use, subject to applicable rights and terms. Service availability and access can change.

For reports contact blackyt@streamit2.me. Include the BRC version and Android version. Leave out passwords, private playlists, cookies, session links and signing material.
