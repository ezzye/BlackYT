# Install or update Blackbird Radio Club (BRC)

[**Download BRC 0.8.2 for Android**](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/Blackbird-Radio-Club-0.8.2.apk) · [Unsigned Media Apps](https://apps.streamit2.me/blackbird-radio-club/) · [Check the file](../android/docs/RELEASE.md)

**Android 8.0 or later · Build 82 · 7.27 MB · Unsigned Media Ltd**

Already using BlackYT? **Leave it installed.** Choose **Update** to keep your library, starred shows and saved finds. If BRC’s **About** screen already shows 0.8.2, there is nothing to do for this release. The store and GitHub supply the same signed app.

## On your phone

1. **Download the APK.** Use the link above on your phone. On the [release page](https://github.com/ezzye/BlackYT/releases/tag/v0.8.2), open **Assets** and choose **Blackbird-Radio-Club-0.8.2.apk**. The source archives are for developers. You don’t need to sign in.
2. **Check the message.** Keep Play Protect on. If Chrome warns you, choose **Cancel** and [check the warning](#chrome-and-play-protect). Otherwise tap **Open** when the download finishes or find the file in **Files → Downloads**.
3. **Check which app opened the file.** If Android asks for permission, open **Settings**. Only enable **Allow from this source** for the app you recognise and trust. It might be your browser, Files or Download Manager. Return to the installer.
4. **Check the name.** Look for **Blackbird Radio Club**. Tap **Install** for a new app or **Update** for an existing Android installation. If you expected an update but only see Install, stop and [ask for help](mailto:blackyt@streamit2.me).
5. **Switch temporary access off**, even if you cancelled. Search Settings for **Install unknown apps**, select the same app and turn **Allow from this source** off. Open BRC and choose **Radar**.

<p>
  <img src="../website/assets/radar/android-source-settings.png" width="36%" alt="Android’s permission for the app opening a downloaded APK">
  <img src="../website/assets/radar/android-update-dialog.png" width="36%" alt="Android offers to update Blackbird Radio Club">
</p>

On a computer? Scan this code with your Android camera to open [the installation page](https://brc.streamit2.me/#install). It opens instructions before downloading.

<img src="../website/assets/radar/install-qr.png" alt="QR code for the BRC installation page" width="178">

No computer, USB debugging or Developer options are required. [Google’s Pixel installation instructions](https://support.google.com/pixelphone/answer/7391672?hl=en-GB) explain the install permission. Menu names vary by phone.

## Try the new shortcut

Open **Radar → Find live track**. Pick a BBC station to see recent songs. To use the artist and title shared by a playing app, choose **Read player** and review the separate, optional notification access request. On Android 13 and later, scroll down and tap **Add to Quick Settings**. You can also add **BRC Find track** by editing the pull-down panel. [How to check a recording and add it to a playlist](MUSIC-RADAR.md#find-live-track)

## Chrome and Play Protect

| What you see | What to do |
| --- | --- |
| Chrome says “File might be harmful” | Choose **Cancel** and check the [publisher’s listing](https://apps.streamit2.me/blackbird-radio-club/#verify). This message appeared before our download. It gives no Play Protect result. |
| Play Protect offers to scan | Leave protection on. Scanning sends app details to Google. If you agree, let the scan finish. Otherwise cancel. |
| A scan fails or can’t finish | Stop and cancel installation. If the check could not finish, try again later. |
| Android blocks installation or flags the app as harmful | Do not install or bypass the block. [Report the exact message privately](mailto:blackyt@streamit2.me). On a managed phone, contact its administrator. |
| The signature, version or file differs | Stop. Keep your installed copy and its data. [Check the APK](../android/docs/RELEASE.md) before doing anything else. |

<p>
  <img src="../website/assets/radar/chrome-warning.png" width="36%" alt="Chrome’s warning before download. We cancelled.">
  <img src="../website/assets/radar/play-protect.png" width="36%" alt="A separate Android 16 Play Protect scan of BRC 0.8.1 said This app looks safe">
</p>

**The examples above cover 0.8.1 only. We have no Play Protect scan result for 0.8.2.**

**What we saw on 14 December 2026.** We cancelled the Chrome download. In a separate test, Google Play Protect scanned the same signed BRC 0.8.1 from the Unsigned Media F-Droid repository on one Android 16 emulator. It said **“This app looks safe”**. That result applies to that scan. It cannot guarantee safety on your phone or establish Google Play approval.

Anyone can [inspect the Android code](../android/) and [verify the package](../android/docs/RELEASE.md). The rules for streaming and downloads are separate from security checks. We found no evidence that streaming volume caused either message.

[See both tests on the website](https://brc.streamit2.me/#safety) · [Chrome warnings](https://support.google.com/chrome/answer/6261569?hl=en-GB) · [Google Play Protect](https://support.google.com/googleplay/answer/2812853?hl=en-GB) · [Streaming terms](../DISCLAIMER.md)

## Manual updates

Check **About** in BRC. Look for a newer version on [Unsigned Media Apps](https://apps.streamit2.me/blackbird-radio-club/) or [GitHub Releases](https://github.com/ezzye/BlackYT/releases/latest). Download it and choose **Update**. BRC has no in-app updater.

The package remains `uk.blackyt.app`. Your old signed Android app can update in place. The retired **BlackYT Phone** web shortcut is a separate programme. If Android reports a signature conflict or an older version, stop. **Don’t uninstall, clear app storage or downgrade.** Your library lives on the device.

## F-Droid updates

You can use the F-Droid client to check for updates, including after installing from GitHub. BRC is in **Unsigned Media Apps**, an independent repository, separate from F-Droid’s main catalogue.

1. Install [F-Droid](https://f-droid.org/) if needed. On the same phone, open [Unsigned Media’s setup page](https://apps.streamit2.me/fdroid/) and choose **Add to F-Droid**. Alternatively, scan the code below in F-Droid or paste the complete address in its repository settings.
2. Check **Unsigned Media Apps** and the full repository fingerprint below before adding it. Keep the repository enabled and refresh the catalogue.
3. Search for **Blackbird Radio Club**. Choose **Update** when offered. If you see **Open**, look under **Versions**. When 0.8.2 (82) is installed and suggested, you’re current for this release.
4. Check the client’s update and notification settings. Your connection preferences and Android permissions can affect when you hear about or install a new version.

<img src="../website/assets/radar/fdroid-qr.png" alt="Scan in F-Droid to add the independent Unsigned Media Apps repository" width="195">

**Repository address**

```text
https://apps.streamit2.me/fdroid/repo?fingerprint=5B484B98F9E983E37E095828EDC43E1203EBDE67E734BC3670F7AEE26C3BC91F
```

**Repository SHA-256 fingerprint**

```text
5B484B98F9E983E37E095828EDC43E1203EBDE67E734BC3670F7AEE26C3BC91F
```

This identifies the catalogue. The Android app has its [own signing certificate](../android/docs/RELEASE.md#check-the-signer). The QR code adds the update source. It does not install an APK.

## Save or share these instructions

[Download the illustrated Android guide](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/BRC-Android-Guide.html) or [read it online](https://brc.streamit2.me/BRC-Android-Guide.html). Open the saved HTML file in a browser. All 17 illustrations are included. Use **Save HTML** or **Share file**. If file sharing isn’t available, attach the downloaded HTML to your message. Installation, updates and online searches still need a connection.

[Try Music Radar](MUSIC-RADAR.md) · [Troubleshooting](TROUBLESHOOTING.md) · [Privacy](../android/PRIVACY.md)
