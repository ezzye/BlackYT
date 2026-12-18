# Blackbird Radio Club troubleshooting

[Install or update](INSTALL.md) · [Check the signed APK](../android/docs/RELEASE.md) · [Frequently asked questions](FAQ.md)

## Download and installation

**Keep Play Protect on.** If Chrome warns you or a check fails, stop. [Compare the Chrome and Play Protect messages](INSTALL.md#chrome-and-play-protect).

| What you see | What to do |
| --- | --- |
| Chrome says “File might be harmful” | Cancel. Check the [publisher and file details](https://apps.streamit2.me/blackbird-radio-club/#verify). A Chrome download warning gives no Play Protect scan result. |
| Play Protect offers a scan | Let it finish if you agree to send app details to Google. Otherwise cancel. If it can’t finish, stop and try later. |
| An app is blocked or flagged as harmful | Don’t install it or switch off protection. [Report the warning privately](mailto:blackyt@streamit2.me) with its exact text. If the phone is managed, ask its administrator. |
| I can’t find the file | On the [0.8.2 release](https://github.com/ezzye/BlackYT/releases/tag/v0.8.2), open **Assets** and select **Blackbird-Radio-Club-0.8.2.apk**. Look under **Files → Downloads**. A source ZIP cannot install the app. |
| Android asks for a setting | Check the app opening the file. Only allow a trusted source temporarily and turn permission off afterwards. No USB debugging or Developer options are needed. |
| Android shows Install when I expected Update, a signature conflict or a downgrade | Stop. Keep your existing installation and data. Check **About**, the package and [signing certificate](../android/docs/RELEASE.md#check-the-signer). Don’t uninstall or clear storage. |
| F-Droid can’t find BRC | [Add the independent Unsigned Media Apps repository](INSTALL.md#f-droid-updates), compare its fingerprint, enable it and refresh. Search **Blackbird Radio Club**. |
| F-Droid shows Open | Look under **Versions**. If the installed and suggested versions are both 0.8.2 (82), no update is needed for this release. Check update and notification preferences for later releases. |

## Music Radar

| What you see | What to try |
| --- | --- |
| Read player shows no song | Make sure exactly one app is playing. Check that the player shares a song and artist. If you see a programme name, date or rewind time, choose a BBC station and check recent tracks. |
| I don’t want to enable notification access | Choose the station directly. **Read player** is optional and appears from Android 8.1 onwards. |
| The song is different | BBC listings can lag or lead a rewound player. Look at earlier songs, refresh, or swap the title and artist in a player suggestion. Verify the mix before saving. |
| I can’t see the shortcut | Edit Quick Settings to add **BRC Find track**. It may appear on a later page. On Android 13 and later you can also add it from the bottom of **Find live track**. [See the steps](MUSIC-RADAR.md#add-the-pull-down-shortcut). |
| No Radar tab | Check **About** in **Blackbird Radio Club**. The old BlackYT Phone browser shortcut belongs to an earlier prototype. [Update the Android app](INSTALL.md). |
| A missing station | Clear filters, switch between **BBC Sounds** and **Internet**, or choose **＋ Add** and use the station’s official public link. |
| No show or an incomplete schedule | Check UK time, **7 days**, another date or **Try again**. Some stations are part-time. Check the broadcaster’s own page. |
| No tracks or the wrong recording | BBC and NTS credits vary. A repeat can use an earlier tracklist. Check **Other recordings**, bookmark the credit, save the episode or use **Mark live** or **Mark time**. [See the worked example](MUSIC-RADAR.md). |
| The show opens outside BRC | Live and Catch-up use the broadcaster’s player. Sign-in, regional limits and availability depend on that service. |

## Search and playback

| What you see | What to try |
| --- | --- |
| Missing results | Check your connection and shorten the search. Try **All videos**. Broaden the include terms and remove exclusions. **Music** depends on the provider’s labels. |
| A song won’t start or shows HTTP 403 | Tap **Retry current song** for a fresh link. BRC already attempts one new resolution after a 403. A refusal can have several causes. Some recordings may be restricted or removed. |
| The track moves but sounds silent | Check the phone’s media volume, the active Bluetooth output, headphones, any separate volume control and the app’s Play/Pause button. Try another available item. |
| Playback stops when the screen turns off | Resume BRC. Check **Settings → Apps → Blackbird Radio Club → App battery usage** for a restriction on background playback. Keep general battery protections in place. |
| Next does nothing | Tap a track to start from that point. **Add** appends to your queue. Playback ends with the loaded list. When offline, BRC can advance to a complete, unexpired cached item or wait for a connection. |
| Swiping doesn’t change tracks | Swipe horizontally across the artwork or mini player. Left advances and right goes back. The queue doesn’t wrap. |
| My queue disappeared | The queue can end when the app process stops. Save a playlist in **Library** to keep a collection. |
| Mobile data use is high | Choose unmetered preparation in **Journey buffer**. Streaming itself still uses your connection. |

## Links, Library and Explore

- **A shared link shows a preview.** Tap the result to start playback. If BRC isn’t offered in the share menu, paste a supported YouTube link into Search.
- **A spoken episode is missing.** Use **All videos** or open **Creators → Videos**. BRC has no RSS subscriptions.
- **A saved episode restarts.** Episodes with 30 seconds or less remaining start again from the beginning.
- **A creator looks empty.** Connect to the internet to fetch their recent videos.
- **An Explore topic disappeared.** Open **Home → Explore → Edit**. Restoring defaults replaces customised topics.
- **I want to clear history.** Use **Clear** for searches or **Home → More → Clear listening history** for recently played items.

## Journey buffer

A green check means a complete item was ready when checked. A half circle means part is saved. A hollow circle means a connection is needed and dots mean BRC is checking. Long-press an icon for details. Buffered seconds in the player describe only the current track.

### Playlist stops at the start despite Ready offline

Check your connection and tap **Retry current song**. If a saved track still stalls, choose **Journey buffer → Clear saved audio**. This removes temporary copies and keeps your playlists. Reopen the playlist on Wi-Fi and allow time to prepare it. The [six-hour limit](JOURNEY-BUFFER.md) still applies.

## Get help

For an ordinary bug, [open an issue](https://github.com/ezzye/BlackYT/issues/new/choose). For a warning, privacy concern or unexpected permission such as microphone access, decline and email [blackyt@streamit2.me](mailto:blackyt@streamit2.me). Include the phone model, Android and BRC versions, exact message and step. Omit private links, listening history, credentials and signing information.
