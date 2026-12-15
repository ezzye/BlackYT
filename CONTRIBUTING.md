# Contributing to Blackbird Radio Club

BRC is an independent Android project from Unsigned Media Ltd. You can help by checking the instructions on your phone, improving accessibility, reporting a missing station or contributing code.

[Start here](README.md) · [Install BRC](docs/INSTALL.md) · [Website](https://blackyt.streamit2.me/) · [Roadmap](ROADMAP.md) · [Terms and credits](DISCLAIMER.md)

## Report a problem or suggest an improvement

Search [existing issues](https://github.com/ezzye/BlackYT/issues) first. Choose [New issue](https://github.com/ezzye/BlackYT/issues/new/choose) for an ordinary bug or idea. Describe what you tried, what you expected, what happened and the exact message. Include your BRC version from **About**, Android version, phone model and download source. For playback, mention Wi-Fi, mobile data or offline use. For Radar, a public station, show, date and relevant step help us repeat the issue.

Use **[blackyt@streamit2.me](mailto:blackyt@streamit2.me)** for private support, security or rights concerns. Redact personal information from screenshots. Leave out passwords, signing material, account details, private playlists, unlisted recordings and temporary media addresses.

## Improve the guides

Open a document on GitHub and choose **Edit this file**. If prompted, create a fork. Preview the change and open a pull request against `ezzye/BlackYT:main`. You can also describe a confusing step in an issue.

The [illustrated website guide](website/guide-source/guide.html) is the source for the offline Android manual. Edit the template and the matching [website text](website/index.html). Check the [website instructions](website/README.md), [release record](android/docs/RELEASE.md) and the Markdown pages together. From the repository root run

```sh
python3 android/tools/package-guide.py
python3 android/tools/package-guide.py --check
```

Keep the Chrome download prompt, Play Protect result and streaming rules separate. Record test dates and versions. Never suggest ignoring a warning. Keep checksums, signing information and F-Droid details specific to their respective files and repositories.

## Contribute code

Discuss substantial changes in an issue first. Fork the project, substitute your GitHub username and use a short branch name.

```sh
git clone https://github.com/YOUR-USERNAME/BlackYT.git
cd BlackYT
git switch -c improve-search
```

- `android/app/src/main/` contains the app, player and Music Radar.
- `android/app/src/test/` and `android/app/src/androidTest/` contain local and device tests.
- `android/fastlane/` contains store text and images.
- `docs/` and `android/docs/` contain guides, architecture and release evidence.
- `website/` mirrors the public website. A commit alone does not deploy it.
- `server.py`, `public/` and `phone/` belong to the [retired prototype](docs/LEGACY-PHONE.md).

Use Java 17, Android SDK Platform 36, Build Tools 35.0.0 and the included Gradle wrapper. Set `ANDROID_HOME` to the SDK directory. Run the following from the repository root.

```sh
cd android
./gradlew --no-daemon :app:assembleDebug :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintRelease
```

Use `gradlew.bat` on Windows. The local checks need no phone or private release key. See [build and verification](android/docs/RELEASE.md) for the unsigned release and exact source revision.

## Testing on Android

Use a separate emulator or test device without a personal BRC library. A debug APK has a different signature from the official release. **Do not uninstall a production app to make a test build fit.**

From the Android project, `./gradlew :app:assembleDebugAndroidTest` builds the device tests. Read each test before running it. Some use real broadcaster or YouTube requests, stream audio, change connectivity, lock the display, alter local test data or require an existing fixture. Use a suitable dedicated device and test only the relevant flows. A full `./gradlew connectedDebugAndroidTest` run requires a prepared test environment.

For affected behaviour, check search, shared links, favourites, schedule dates, track matching, Library progress, queue order, temporary audio and screen-off controls. Report what ran and what remains untested. A muted automated check cannot establish audible quality.

## Open a pull request

Push your branch to your fork with `git push -u origin improve-search`. Choose **Compare & pull request** with `ezzye/BlackYT:main` as the base. Explain the problem and resulting behaviour. Link related issues, list checks and limitations and add screenshots where useful. Keep them free of personal information.

The Android component is [GPL-3.0-or-later](android/LICENSE). Preserve applicable headers, [notices](android/NOTICE) and [third-party credits](THIRD_PARTY_NOTICES.md). The legacy prototype has separate licensing. Submit only code and assets you have the right to contribute. Keep signing files, private logs, credentials and generated APKs out of commits.

Be constructive and welcome contributors at every level. A GitHub account is required to submit changes. Anyone can download the public app.
