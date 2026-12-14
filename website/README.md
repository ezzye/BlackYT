# BlackYT for Android · product website

[Live website](https://blackyt.streamit2.me/) · [Music Radar tour](https://blackyt.streamit2.me/#radar) · [Install on Android](https://blackyt.streamit2.me/#install)

Follow DJ Target on BBC Radio 1Xtra from the station finder to a BlackYT playlist. The five steps use Android screens from v0.8.0. Schedules, available episodes and recordings change. Music Radar opens the broadcaster’s player and can look up a credited song on YouTube Music.

[![BlackYT, with the Android download and Music Radar on a phone](../docs/images/blackyt-website.png)](https://blackyt.streamit2.me/)

[See the phone walkthrough](../docs/images/blackyt-website-track.png) · [See installation on a phone](../docs/images/blackyt-website-install.png)

## Preview a change

Run this command from the repository root, then open [the local preview](http://127.0.0.1:8000/). No build tools or package installation are needed.

```sh
python3 -m http.server 8000 --bind 127.0.0.1 --directory website
```

- Edit `website/index.html` for the text, screenshots and links. The full tour, help, downloads and instructions work with JavaScript disabled.
- `assets/site.css` handles responsive layouts. `assets/site.js` adds the mobile menu, step controls, screen enlargement, section links and offline guide sharing.
- `assets/radar/` contains the station artwork, BlackYT bird, Android screenshots and installation QR. The station SVGs are based on the GPL-3.0-or-later Android artwork in `RadarArtwork.java`. Keep the attribution and [licence](../android/LICENSE).
- Keep the approved film `BlackYT-Stay-in-the-Flow-FIXED-v3.mp4`, credits and `flow-captions.vtt` together. Play only on request. Retain the earlier-version labels on older screenshots.

## Update a release

1. Use the [latest signed APK](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) and [release notes](https://github.com/ezzye/BlackYT/releases/latest). Keep the filename `BlackYT.apk` on GitHub. Existing historical download paths are preserved for old bookmarks. Do not add another APK to the website.
2. Check the [file hash and signer](../android/docs/RELEASE.md#check-the-apk). Update the version label, size, Android requirement, screenshots, walkthrough and sitemap date as appropriate. The v0.8.0 APK is 7,262,045 bytes, version code 79.
3. Regenerate the [offline guide](../android/docs/RELEASE.md#update-the-offline-guide). The copy in `BlackYT-Android-Guide.html` should equal the [downloadable release asset](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT-Android-Guide.html). The Save button requests the original file from GitHub because web hosts can modify served HTML.
4. For native file sharing, update the GitHub tag and SHA-256 in `assets/site.js` together. The Share button fetches the tagged guide only on request, checks its digest and offers the file to the device. Unsupported or failed sharing falls back to the GitHub download. Cancelling the share sheet leaves the file alone.
5. Keep the QR linked to the [illustrated GitHub instructions](../docs/INSTALL.md). Scan the rendered QR at desktop width. Confirm the latest APK link is visible at phone width.

## Check and publish

- Try a narrow phone and a desktop. Check keyboard and touch navigation through all five steps, Escape in the enlarged view, the Android prompts, help links, captions and guide download. Check the guide with the network off. Keep Play Protect on.
- Open the page signed out. Verify the APK and guide against `SHA256SUMS.txt` on the [latest release](https://github.com/ezzye/BlackYT/releases/latest). Check that loading the site alone starts no player or APK download.
- The [public website source](https://github.com/ezzye/BlackYT/tree/main/website) tracks the live page and its assets. The managed site uses `dist/` and may retain additional historical files. A GitHub commit alone does not deploy it. Synchronise changes to the existing site, preserve its hosting configuration and domain, then use the Sites workflow to save and publish that revision. Check the live page and both GitHub downloads again.
- Preserve the privacy explanation, source links, credit, disclaimer and Android-only wording. The page adds no analytics, third-party player, signup or advertising script. Hosts process normal network requests.
