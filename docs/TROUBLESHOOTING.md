# BlackYT troubleshooting

[Download BlackYT.apk](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) · [Installation and updates](INSTALL.md) · [Check the release](../android/docs/RELEASE.md)

Start with the issue that best matches what you see. For safety warnings about the APK, follow the stop instructions below; do not turn off Android protections to make an installation proceed.

## Download and installation

| What you see | What to do |
| --- | --- |
| Release page or APK is missing | Open the [latest GitHub release](https://github.com/ezzye/BlackYT/releases/latest) in your phone browser, expand **Assets** and select **BlackYT.apk**. The source archives are for developers. |
| I cannot find the downloaded APK | Open **Chrome → ⋮ → Downloads** or **Files → Downloads**. Look for the most recent **BlackYT.apk**. Wait until the download is complete. |
| Android asks to allow this source | Check Android is showing the browser, Files or Download Manager you used. If you trust the download, allow that source only and turn it off again afterwards. [See screenshots and instructions](INSTALL.md). |
| Play Protect offers a scan | Read [Google’s explanation](https://support.google.com/googleplay/answer/2812853). If you agree, choose **Scan app** and wait for the result. Otherwise cancel. |
| An app is flagged, verification fails or a device policy blocks it | Stop. Leave Play Protect and other protections on. Ask the maintainer or your device administrator. [Android developer verification FAQ](https://developer.android.com/developer-verification/guides/faq). |
| “App not installed,” “Problem parsing the package,” or the download will not open | Check that the phone runs Android 8.0 or newer, that the download completed, and that the name ends exactly in `.apk`. Download the APK asset again from the release page. If the same message remains, stop and contact the maintainer with the message and phone model. |
| “App not installed because the package conflicts with an existing package” or a signature error | Do not uninstall your current app or clear its data to experiment. Updates need the same signing key as the installed copy. Contact the maintainer and include the exact error. |
| Settings asks for Developer options or USB debugging | A normal phone install should not need either setting. Do not switch them on for this installation. If Android or a managed-device policy requires extra verification, stop and contact the maintainer or administrator. |

## Music Radar

| What you see | What to try |
| --- | --- |
| No Radar tab | Open **BlackYT**. Check the [release version](../android/docs/RELEASE.md) and [update](INSTALL.md) if needed. The older BlackYT Phone web shortcut is separate. |
| I cannot find my station | Check spelling and clear active filters. Switch between **BBC Sounds** and **Internet**. If the directory has no usable page, try **＋ Add → Add station** with its official HTTPS website. |
| Some days are missing | Tap **Try again** or open **BBC Sounds ↗**. Schedules use UK time. A service may be part-time. Check **7 days** and try a different date. |
| No tracklist or song match | Check the broadcaster’s episode page. Some shows have no credits. For an unlisted mix, keep the episode or bookmark the credit in **Saved finds**. A different recording may be offered. Check artist, title and version before adding it. |
| The show opens outside BlackYT | Live and catch-up playback uses the broadcaster’s site or app. Availability, sign-in and regional restrictions are up to the broadcaster. |

## Search and playback

| What you see | What to do |
| --- | --- |
| Search returns no results | Check internet access, try a shorter song or artist name, choose **All videos**, and clear or broaden terms in **Filters**. Include-any keeps a result if any term appears; exclude-any removes it if any term appears. Exclude takes priority. |
| Recent searches or played tracks should be cleared | Use **Clear** for search history or **Home → More (⋮) → Clear listening history** for played tracks. Up to eight search phrases and 12 recently played public-metadata entries are stored locally. |
| Load more stops returning items | Results are paged up to a cap of 200. Try a shorter or more specific search phrase. |
| A result is missing | Choose **All videos**. YT labels are not always complete, so Music classification may omit a wanted result. |
| A result does not start, or you see an HTTP 403/network error | Check that the phone is online and tap **Retry current song**. BlackYT first attempts one fresh stream link automatically after a 403. Retry asks again if the failure remains. Try another result if it remains unavailable. Some videos may be restricted or blocked, and YT can change its service. |
| The song is playing but I hear nothing | Check the phone's media volume, mute setting, Bluetooth output, connected headphones, and the app's Play/Pause control. Check whether Android routed audio to another connected device. Then try another result. |
| Playback stops when the screen turns off | Reopen BlackYT and resume. Check only BlackYT's app-specific battery setting, if your phone provides one: **Settings → Apps → BlackYT → App battery usage**. On Pixels this may be shown as **Allow background usage**. Keep the general battery optimization setting at its recommended value; do not disable optimization for all apps. Android and manufacturers may still stop background work. [Google Pixel battery guidance](https://support.google.com/pixelphone/answer/6090599). |
| Next does nothing, or the queue is empty | **Add** appends to the queue; it does not start playback. Tap a result to start its displayed list. Next advances through the queue. Offline, missing or partial items are skipped for a fully cached, unexpired item in the same queue; if none is ready, playback waits for a connection. |
| A swipe does not change tracks, or a short drag skips | Swipe horizontally across the artwork or miniplayer: left goes to the next queued track and right goes to the previous one. Short vertical drags and taps should not skip. The queue does not wrap at its first or last item. |
| My queue disappeared | The queue lasts only for the current app session. Force-stopping BlackYT, the phone restarting, or Android ending its process can clear it. Pressing Home or locking the screen while music plays is supported. Recent search phrases are saved separately, up to eight. |
| Mobile-data playback uses too much data | Streaming uses your phone's data plan. Prefer Wi-Fi when available or stop playback. Journey buffer can temporarily cache some audio for offline gaps; it is not a permanent download library. |

## Links, Library, and Explore

| What you see | What to do |
| --- | --- |
| BlackYT does not appear in Share/Open | Choose Copy link and paste the YT link into BlackYT Search. Supported public video links include `youtu.be`; availability also depends on Android’s app chooser. |
| A shared link shows a preview but does not play | That is expected. Tap its video result to start playback. The preview does not autoplay. A timestamp such as `t=205s` starts at 3:25 after you select the result. |
| I cannot find a spoken episode | Choose **All videos** and try the show, guest, or topic name. Choose **Creators** to search for a channel; open it to browse Videos and use **Load more**. BlackYT does not automatically label videos as podcasts. |
| A saved episode is missing or starts at the beginning | Open **Library** and check Saved episodes. If 30 seconds or less remained, beginning playback is intentional. See [verification-v0.5.0.json](../android/docs/verification-v0.5.0.json) for final persistence checks. |
| A saved creator has no current videos | Open it while connected to the internet; Library stores the creator link and fetches its latest videos when tapped. |
| My Explore topic disappeared | Open **Home → Edit** beside Explore. Restore defaults replaces the list with starter topics; removed topics are not recovered individually. |


## App and device questions

- **I see BlackYT Phone and BlackYT.** BlackYT is the native app. BlackYT Phone is an older Chrome shortcut that relies on Termux; it is not needed for the native app.
- **I am using an iPhone or iPad.** BlackYT currently supports Android only. iOS is planned, with no release date.
- **The app asks for microphone, contacts, or photos.** The normal app does not need those permissions. Decline and contact the maintainer if such a prompt appears.
- **An update will not install over my current app.** Do not uninstall first if you want to retain app data. Send the exact message and whether your installed app is named BlackYT or BlackYT Phone to the maintainer.

If these steps do not help, [open a support issue](https://github.com/ezzye/BlackYT/issues/new) and include the phone model, Android version, exact error text, and which step you reached. Do not send passwords, signing keys, access tokens, or private account information.


## Journey buffer

BlackYT includes a six-hour bounded audio cache and stronger rebuffering. See the [journey-buffer guide](JOURNEY-BUFFER.md) for installation, network/data controls, limits and the completed controlled Pixel test and remaining real-journey listening check.

### What does the small saved-audio icon mean?

A green check means **Ready offline**: the whole selected audio file is currently saved and unexpired. A half circle is **Part saved**, an empty circle is **Needs connection**, and dots mean **Checking**. Long-press for the full explanation. The current player’s buffered seconds are separate from whole-item readiness. Icons update while visible and on returning to the app. See the [journey-buffer guide](JOURNEY-BUFFER.md).

## Playlist stops at the start despite Ready offline

[Update BlackYT](INSTALL.md) over the installed app. Keep your existing copy and its data. BlackYT can refresh a conflicting temporary buffer once without mixing audio formats.

If still stuck, open track options and choose **Retry current song**, then check your connection. As a last resort, open Journey buffer and choose **Clear saved audio**. This clears the six-hour temporary cache, not your saved playlists. Ready offline reflects audio saved at that time; it cannot guarantee indefinite service availability. Buffered seconds count the current song only.

If playback appears to start but Bluetooth is silent, check the connected audio output and media volume on both phone and device. The fixed buffer-format issue has not been proven to be caused by Bluetooth.
