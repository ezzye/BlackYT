# Blackbird Radio Club for Android

[Public website](https://brc.streamit2.me/) · [Find live track](https://brc.streamit2.me/#find-track) · [Music Radar](https://brc.streamit2.me/#radar) · [Play Protect and streaming](https://brc.streamit2.me/#safety) · [Android guide](https://brc.streamit2.me/BRC-Android-Guide.html)

The product site belongs to Unsigned Media Ltd. The current release is BRC 0.8.2, build 82, for Android 8.0 and later. The [official installer and notes](https://apps.streamit2.me/blackbird-radio-club/), [open source](https://apps.streamit2.me/source/) and [independent F-Droid repository](https://apps.streamit2.me/fdroid/) are on Unsigned Media Apps. The Android package stays `uk.blackyt.app` for in-place updates. Retain the domain, support email, old bookmarks and historical releases.

The live track section shows a Radio 1 check in BRC 0.8.2 on Android 16. Station lookup works without notification access. Read player needs separate, optional access and can only suggest details shared by a playing app. Chrome and Play Protect examples are from build 80 only.

## Preview

Serve the static site from the repository root with `python3 -m http.server 8000 --bind 127.0.0.1 --directory website` and open [the local preview](http://127.0.0.1:8000/). The installation links, five-step tour, help, film, captions and guide are accessible without scripting. Scripts add keyboard and touch navigation, image enlargement and file sharing.

## Films

[What was that tune?](https://brc.streamit2.me/#watch) is the 57-second BRC guide. Its MP4, poster and English steps live together in the public assets folder. The clean excerpt of [Three Dots Bounce by Posh Thug](https://soundcloud.com/ezzye-1/three-dots-bounce) comes from Ezzy Elliott’s SoundCloud. The full track has explicit lyrics. Keep the music credit with the film. The earlier [Stay in the Flow](https://brc.streamit2.me/#original-film) film has separate credits and captions.

## Release checklist

1. Compare the newest approved signed index entry with the APK in the public listing. Check both index formats, the package, Android minimum, version, build, signer, hash, size, download name and corresponding source tag. Keep the app signing certificate separate from the repository fingerprint. Retain the original keys and package. Stop on any mismatch.
2. Update the three APK links, social previews, structured data, installer text, source links, checksums and notices in `website/index.html` and the standalone template in `website/guide-source/guide.html`. Check the name saved by a browser. GitHub also offers the [same signed BRC 0.8.1 file](https://github.com/ezzye/BlackYT/releases/tag/v0.8.1). Follow the [release checks](../android/docs/RELEASE.md) and preserve the earlier download aliases.
3. Keep the Chrome warning and Play Protect result separate. The download prompt was cancelled. A different installation from our F-Droid repository produced the recorded Play Protect result. Keep each statement scoped to the exact release, test device and date. Remove the statement and screenshot when the tested bytes change unless new evidence is available. Describe genuine warnings separately from copyright, streaming and distribution rules. No test is a guarantee.
4. Use public Android screens without personal details. Check episode date, song, mix, bookmarks and Library. The original film and its verbatim captions are historical. Keep their credits and the link to current installation instructions. The bird and station artwork retain the [app licence](https://apps.streamit2.me/source/GPL-3.0.txt) and [attribution](https://apps.streamit2.me/source/NOTICE.txt).
5. Run `python3 website/guide-source/build.py` with Python 3.9 or later. This embeds the local illustrations, refreshes the content-addressed download, pins its digest in the sharing script and updates script and stylesheet cache keys. The raw file has a .bin extension because the web host can add markup to HTML. Save and Share return the original HTML. Run `python3 website/guide-source/build.py --check` and compare saved, shared and offline bytes. The guide template should keep browser-normalised HTML with no trailing newline after the closing tag.
6. Update the sitemap and refresh asset version suffixes after replacing images. Scan the rendered installation QR to open the website’s install section. The F-Droid QR must contain the HTTPS repository URL with the verified fingerprint. Check the F-Droid link and its manual fallback. No signing material, test logs or personal screenshots belong here.
7. Run `python3 android/tools/package-guide.py --check` from the repository root to verify the other offline copies. Test at narrow phone and desktop widths with touch, keyboard and scripting disabled. Check all five tour steps, the image dialog, help, captions, current support links, update instructions, Play Protect section, old guide bookmarks and new downloads. Test the guide offline. Keep the established Android distribution and the website deployment independent.
8. Publish to the existing public project with the same domain and hosting configuration. Recheck anonymous responses, downloads and checksums on the public address. Preserve the previous managed version for rollback.

The website mirror follows the managed public site. A GitHub commit alone does not change the deployed website. Its historical Android files are retained separately.
