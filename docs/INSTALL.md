# Install BlackYT on Android

## [Download BlackYT.apk ↓](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk)

**Android 8.0 or newer · v0.8.0 · 7.26 MB.** This is an Android app you install from GitHub. You need internet and a phone. No account, computer, root access or developer settings are needed.

**Already using BlackYT?** Finish listening, leave the app installed and choose **Update** when prompted. Updates are manual. Uninstalling or clearing storage deletes your local playlists, saved shows and listening history. Your queue can close during the update.

## On your phone

1. **Download.** Use the link above. If you prefer the [release page](https://github.com/ezzye/BlackYT/releases/latest), expand **Assets** and tap **BlackYT.apk**. The ZIP and tar.gz files contain source code.
2. **Open.** Wait for the download to finish. Tap **Open**, or find **BlackYT.apk** in **Chrome → ⋮ → Downloads** or **Files → Downloads**.
3. **Check the source.** If Android asks whether this app may install unknown apps, tap **Settings**. Check the name of the app you used to open the file. It may be **Chrome**, **Files** or **Download Manager**. Only if you recognise it and trust this download, switch on **Allow from this source** for that app. Go back if necessary.
4. **Install or update.** Check the name is **BlackYT**. Tap **Install** for a first copy or **Update** for an existing one, then **Open**. Look for **Radar** between Search and Library.
5. **Restore the setting.** If you enabled the permission, turn it off again for that same app. On a Pixel use **Settings → Apps → Special app access → Install unknown apps**. On other phones search Settings for *Install unknown apps*.

> Keep Play Protect on. If you see **App scan recommended**, [Google explains what the scan sends](https://support.google.com/googleplay/answer/2812853). Choose **Scan app** if you agree, or cancel the install. If you see a harmful-app, verification, work or school block, stop. Contact the maintainer or device administrator. [Google Pixel help](https://support.google.com/pixelphone/answer/7391672) · [Android verification guidance](https://developer.android.com/developer-verification/guides/faq)

<details>
<summary>See the Android permission and update screens</summary>

These examples are from Android 16. Here the file opened through Download Manager. The first screenshot shows the permission turned off. The second shows an existing BlackYT installation. A first installation offers **Install**.

<img src="images/android-source-settings.png" width="240" alt="Install unknown apps for Download Manager, with Allow from this source off">
<img src="images/android-update-dialog.png" width="240" alt="BlackYT update confirmation with Cancel and Update">

</details>

## Try Music Radar

Open **Radar → Find shows**. Search for **1Xtra**, choose **BBC Radio 1Xtra**, tap **7 days** and search for **DJ Target**. Tap the star to save the show. Open its name, choose an episode with credits and tap **＋ Playlist** beside a track. Confirm the right recording and choose a playlist. If the version you heard is missing, bookmark the credit in **Saved finds**.

[Station, show and tracklist walkthrough](../android/README.md#music-radar) · [What stays on your phone](../android/docs/PRIVACY.md#music-radar)

## If you get stuck

- **No APK visible?** Open this page in your phone browser. Use the [direct download](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) or expand **Assets** on the release page. You can ignore GitHub’s **Code** button.
- **Update refused or signature conflict?** Keep your current app and its data. Check the [release and certificate](../android/docs/RELEASE.md#check-the-apk). A copy built with another key cannot update the official app in place.
- **No Radar tab?** Check **Settings → Apps → BlackYT** for version **0.8.0-native**. The older **BlackYT Phone** shortcut opens a separate app.
- **Other problem?** Read [Troubleshooting](TROUBLESHOOTING.md) or [FAQ](FAQ.md). Send the Android version, phone model and exact error to [the maintainer](mailto:blackyt@streamit2.me). Leave out personal details and private links.

## Save or share these instructions

[Save the offline HTML guide](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT-Android-Guide.html) and open it in a browser. Choose **Share file**, or **Save HTML** and attach the saved file. Reading the guide works offline. Downloading the app, online search and radio services need internet access. To send someone the latest instructions, share [this GitHub page](https://github.com/ezzye/BlackYT/blob/main/docs/INSTALL.md).

[Build from source](../android/README.md#build-from-source) · [Release checks and hashes](../android/docs/RELEASE.md) · [Earlier BlackYT Phone documentation](LEGACY-PHONE.md) · [Suggest an edit](../CONTRIBUTING.md)

<details>
<summary>More on playback, saving episodes and earlier phone checks</summary>

## Home, search, and playback

Bottom navigation has **Home**, **Search**, **Radar**, **Library** and **Queue**. Home includes **Jump back in** and editable Explore topics. Search offers **Music**, **All videos**, and **Creators**. All videos can find talks, interviews, lectures, podcasts, music and other public YT videos. Spoken discovery uses video search and creator browsing; BlackYT does not label videos automatically as podcasts and has no podcast directory, RSS reader, or subscription system. Recently played history stores public track metadata and original artwork references locally; **Home → More (⋮) → Clear listening history** removes it.

Search uses a compact field with a Search action and keyboard Search/Enter submission. Choose **Music**, **All videos**, or **Creators**. Video search has optional Filters for include-any and exclude-any terms. Open a creator to browse its Videos page, load more, and save that creator. You can share a supported YT link to BlackYT or open it from another app. BlackYT shows a preview without autoplay and retains supported timestamps such as `t=205s` (3:25). Tapping a result starts the displayed list at that item; **Add** appends it to the queue. Queue tracks can be removed.

A miniplayer appears above the bottom navigation only while a track is current. Tap it to open full **Now Playing**; Back returns. The full player provides seeking, Previous, Play/Pause, Next, Queue, and **More**, with Stop and Retry under More. Track starts and button presses show immediate visual feedback. Swipe across the artwork or miniplayer left for next and right for previous; short vertical drags do not skip. The FIFO queue does not wrap at either end and lasts for the current app session.

Tap a row in a playlist, search results, creator videos, suggestions, saved episodes or history to start the displayed list at that item. Playback continues through the loaded list and stops at its end; load more results before selecting a row to include them. Add still appends to the queue. A saved episode resumes its position and a shared link keeps its timestamp. Pause and Stop remain in control. When offline, BlackYT skips missing or partial items to the next fully cached, unexpired item in the same queue; if none is ready, it waits for a connection. The queue stays intact. No setting is needed.

Audio streams directly over HTTPS from YT's Googlevideo host to the phone. Journey buffer temporarily caches audio; there is no permanent offline download library or sign-in. YT can change its service and availability.

Tap a bookmark to save an episode in **Library**. Its metadata and listening progress stay on the phone; tapping it later resumes playback, unless 30 seconds or less remain, in which case it starts from the beginning. Saved creators are local too; opening one fetches its latest videos over the internet. Library entries are links, not offline audio. On Home, use **Edit** beside Explore to add a topic, edit its name or search phrase, move it, remove it, or restore the defaults. These features need no account or cloud sync.

## v0.5.0 phone checks

The phone journey passed: a shared `youtu.be` link with `t=205s` opened a preview without autoplay and played from 205 seconds when selected; the saved episode retained that resume point after recreating the Library activity. A Wes Roth creator search opened its Videos page, paged results, saved the creator, and reopened its latest videos from Library. Explore add/edit persisted and the edited topic launched an All videos search. With the activity finished, Media3 playback continued muted for 35 seconds with the screen locked and display off. See [verification-v0.5.0.json](../android/docs/verification-v0.5.0.json) for final automated results. This muted check does not establish audible acceptance. Other devices are unverified.

</details>
