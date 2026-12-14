# BlackYT FAQ

[Download BlackYT.apk](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) · [Installation and updates](INSTALL.md) · [Check the release](../android/docs/RELEASE.md)

## Which devices can run BlackYT?

BlackYT is for Android only and requires Android 8.0 or newer. iPhone and iPad are not supported now. An iOS app is planned for later, with no release date. The v0.5.0 phone journey passed the share-preview, timestamp, creator, Library, Explore, and muted screen-off checks described below. Other devices and audible acceptance are not established.

## Do I need Developer options, USB debugging, or a computer?

No. A normal install from the public release needs only the Android phone and an internet connection. Developer options and USB debugging are for developers installing test builds from a computer. BlackYT does not need root access, bootloader unlocking, or a custom certificate.

## Why does Android ask for permission to install apps?

The permission belongs to the app that opens the APK. Check the name displayed by Android. It may be Chrome, Files or Download Manager. If you recognise the source and trust the download, grant it just for installation and turn it off again afterwards. See the [Android screenshots and instructions](INSTALL.md).

If Google Play Protect offers to scan a new app, [review what the scan sends](https://support.google.com/googleplay/answer/2812853). Choose **Scan app** if you agree or cancel. Keep protection on. Stop if you get a harmful-app warning, verification failure or device administrator block.

## How do I install it?

[Download BlackYT.apk](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) on your Android phone. Open the finished download and choose **Install** or **Update**. See the [full guide](INSTALL.md). Anyone can download and read the documentation without a GitHub account.

## How do I add a station, show or track?

- **Station.** In **Radar → Find stations** browse BBC Sounds or choose **Internet** to search by station name or genre. Only suitable public website links appear. Check the address. **＋ Add** also lets you enter a station or show yourself.
- **Show.** In **Find shows**, choose a BBC station, tap **7 days** and search by presenter. Star the show. **★ Favourites** keeps it handy even if you remove its station.
- **Track.** Open a BBC or NTS episode with published credits. Tap **＋ Playlist**, check the suggested recording and choose a local playlist. A remix or a radio edit can be different. You can keep the credit in **Saved finds** without selecting a recording.

Live and catch-up audio opens at the broadcaster. External services may require an account or limit access. BlackYT does not copy a broadcast, identify audio through the microphone or write to a Spotify account. Read the [Radar walkthrough](../android/README.md#music-radar).

## Why is the app called BlackYT when my old icon says BlackYT Phone?

**BlackYT** is the native Android app. **BlackYT Phone** is an older home-screen PWA shortcut that needs Termux and Chrome. The native app does not need either one. You can leave the old shortcut installed while trying the native app.

## What is new in v0.4.2?

The v0.4.2 release adds a clearer bird-and-headphones launcher icon, including an Android themed-icon version, plus immediate visual feedback when starting tracks and pressing controls. Swipe left or right across artwork or the miniplayer to move through the queue; short vertical drags do not skip, and queue ends do not wrap. The app also has Home, Search, and Queue navigation; Home's Jump back in row and six example Explore search shortcuts; Music/All videos search, filters and pages; and a Now Playing screen with seeking, Previous, Play/Pause, Next, Queue, Stop and Retry.

## Why did a video play in the wrong language?

The v0.5.1 release introduced preference for a creator’s original audio when YT identifies it, in any language. The current release retains this behavior. If original-audio information is unavailable, BlackYT may use an alternate track; there is no manual audio-track selector.

## What is new in v0.5.0?

Share or open a supported YT video link in BlackYT to see a preview without autoplay. `youtu.be` links and timestamps are supported; for example, `t=205s` starts at 3:25 after you choose to play. Search offers **Music**, **All videos**, and **Creators**; open a creator to browse and page through its Videos, then save it to Library. Library saves episode metadata and listening progress and keeps saved creators on the phone. Episodes within 30 seconds of the end resume from the beginning. Explore topics can be added, edited, moved, removed, or restored to defaults. There is no account or cloud sync, offline audio, podcast directory, RSS reader, or subscription system.

## Can I listen to podcasts, and are the Explore tiles a limited catalog?

Explore topics are editable search shortcuts, not a fixed catalog. Add or edit a topic name and search phrase, move it, remove it, or restore the starter set. Spoken videos available through YT can be found with **Search → All videos** or **Creators** channel browsing. BlackYT does not have a podcast directory, RSS reader, or subscription system.

## How do Play and Add differ?

Tap a row in a playlist, search results, creator videos, suggestions, saved episodes or history to start the displayed list at that item. Playback continues through the loaded list and stops at its end; load more results before selecting a row to include them. Add still appends to the queue. A saved episode resumes its position and a shared link keeps its timestamp. Pause and Stop remain in control. When offline, BlackYT skips missing or partial items to the next fully cached, unexpired item in the same queue; if none is ready, it waits for a connection. The queue stays intact. No setting is needed.

## What do the filters do?

Choose **Music** or **All videos** in Search. Music classification depends on YT metadata and can be incomplete. Include terms keep results containing any listed word; exclude terms remove results containing any listed word. Exclude takes priority when a word appears in both fields. Matching uses available title and channel text.

## Does BlackYT download songs or need an account?

There is no permanent download library. It streams audio to the phone and can temporarily cache some audio for offline gaps. Library saves episode links, metadata, and resume progress, not audio files. Saved creators fetch videos when opened and also need internet. There is no BlackYT sign-in or hosting account. Mobile-data and battery use depend on how long you listen and on your device and network plan.

## What permissions does BlackYT need?

It needs internet access to search and stream. While music plays, Android can show media controls; their visibility depends on your notification and lock-screen settings. It does not need microphone, contacts, or photo access for normal listening.

## Why does playback stop after I close the app?

The queue is kept in the running app session and can be lost if Android stops BlackYT, you force-stop it, or the phone restarts. Saved episodes, progress, creators, and Explore edits persist locally in Library and Home. Recent search phrases (up to eight) and recently played public track metadata (up to 12) are stored separately; search history has Clear; listening history is cleared from **Home → More (⋮) → Clear listening history**. No automatic recommendation service fills Home.

## Can I install an update over my existing copy?

Yes, install the new APK over the installed BlackYT app. Updates must have the same release signing key. Do not uninstall first if Android reports a signature conflict; contact the maintainer, because uninstalling may remove app data and would make this a fresh installation rather than an in-place update.

## What if a YT link fails?

Check your connection and tap **Retry current song** to request a fresh stream link. Some links may be unavailable, restricted, or blocked, and YT can change its service. See [TROUBLESHOOTING.md](TROUBLESHOOTING.md) for specific messages and next steps.

## Can I listen to spoken YT videos like a podcast?

Yes. Choose **Search → All videos** for spoken videos or **Creators** to find a channel and browse its Videos. The phone journey passed for the [Wes Roth link supplied by the owner](https://www.youtube.com/watch?v=EmaXeEdlJkI&t=205s): BlackYT previewed the shared link without autoplay, then started at 3:25 after selection. The episode’s saved resume position persisted after the Library activity was recreated. Individual videos depend on YT availability. BlackYT does not provide a podcast directory, RSS reader, or podcast subscriptions.


## What has been checked on a phone in v0.5.0?

The exercised journey passed for shared-link preview and timestamped playback, Library resume after activity recreation, Wes Roth creator search and Videos paging, save/reopen creator fetch, Explore add/edit and All videos search, and 35 seconds of muted screen-off playback with the activity finished. See [verification-v0.5.0.json](../android/docs/verification-v0.5.0.json) for final automated results. Other phones and audible acceptance are not established by this check.

## Does a 403 error mean a geographic block?

A 403 is an HTTP refusal, and does not identify its cause. In the Pixel checks an earlier music-stream 403 was followed by successful fresh requests and playback of that same video. A geographic block was not established. Temporary stream addresses and differences in client requests can also matter. BlackYT automatically requests one fresh stream address after a 403. If it still fails, try **Retry current song**, or choose another available upload. Comparing the same video in the official YT app on the same phone and network can help identify a content restriction. Respect any country or rights restriction shown there; BlackYT does not promise access to every result.

See [YT region-availability help](https://support.google.com/youtube/answer/92571?hl=en) and [Android's HTTP playback error reference](https://developer.android.com/reference/androidx/media3/common/PlaybackException#ERROR_CODE_IO_BAD_HTTP_STATUS).

Final v0.5.0 checks: **20 release unit tests and 14 phone instrumentation tests passed**; release lint had zero errors and 19 warnings. A complete 208.564-second song advanced naturally to the next queued track on mobile data. The full two-minute sample stayed locked/display asleep, and both conditions held at the next track. USB remained connected; playback was app-muted. See the versioned verification JSON for evidence and limits.


## Journey buffer

BlackYT includes a six-hour bounded audio cache and stronger rebuffering. See the [journey-buffer guide](JOURNEY-BUFFER.md) for installation, network/data controls, limits and the completed controlled Pixel test and remaining real-journey listening check.

### What does the small saved-audio icon mean?

A green check means **Ready offline**: the whole selected audio file is currently saved and unexpired. A half circle is **Part saved**, an empty circle is **Needs connection**, and dots mean **Checking**. Long-press for the full explanation. The current player’s buffered seconds are separate from whole-item readiness. Icons update while visible and on returning to the app. See the [journey-buffer guide](JOURNEY-BUFFER.md).
