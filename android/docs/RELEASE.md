# Check and build BlackYT for Android

For a phone install, start with the [illustrated installation steps](../../docs/INSTALL.md). The commands below are optional.

## Check the APK

This page describes **[v0.8.0](https://github.com/ezzye/BlackYT/releases/tag/v0.8.0)**. Keep the files and hashes for the same version together. The [latest APK](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) will change when a later version ships.

| Item | v0.8.0 |
| --- | --- |
| Installer | [BlackYT.apk](https://github.com/ezzye/BlackYT/releases/download/v0.8.0/BlackYT.apk) · 7,262,045 bytes |
| Application ID | `uk.blackyt.app` |
| Android | 8.0 (API 26) and newer |
| Version | `0.8.0-native` · versionCode 79 |
| APK SHA-256 | `9a2026a1c3ed0d44998be3bb152571e01f5801b813ce00c4d5d92e47ac16d9a4` |
| Signing certificate SHA-256 | `6a475af54a417cdcf425f38bd599227d29b6cd8d4e31ddc1346fe00d475bacf8` |
| Contents | [Source at the tag](https://github.com/ezzye/BlackYT/tree/v0.8.0/android) · [Licence](../LICENSE) · [Notices](../NOTICE) · [Test report](verification-v0.8.0.json) |

### Check the download

Download the [APK](https://github.com/ezzye/BlackYT/releases/download/v0.8.0/BlackYT.apk) and [SHA256SUMS.txt](https://github.com/ezzye/BlackYT/releases/download/v0.8.0/SHA256SUMS.txt). The checksum file also covers the [offline guide](https://github.com/ezzye/BlackYT/releases/download/v0.8.0/BlackYT-Android-Guide.html). For just the APK, run one of these commands from its folder and compare the result with the **APK SHA-256** above.

| Platform | Command |
| --- | --- |
| Windows PowerShell | `Get-FileHash -Algorithm SHA256 .\BlackYT.apk` |
| macOS | `shasum -a 256 BlackYT.apk` |
| Linux | `sha256sum BlackYT.apk` |

### Check the signer

With Android SDK Build Tools on your path, run this command against the downloaded file.

```sh
apksigner verify --verbose --print-certs BlackYT.apk
```

Check that verification succeeds and compare **Signer #1 certificate SHA-256 digest** with the signing certificate above. Android’s [apksigner reference](https://developer.android.com/tools/apksigner) describes this check. The previous [v0.7.0-rc5 installer](https://github.com/ezzye/BlackYT/releases/download/v0.7.0-rc5/BlackYT-Android-v0.7.0-rc5.apk) has the same signer. You can use a previously trusted copy for comparison.

The file hash identifies one exact download. The signing certificate identifies the key used for updates. A checksum on the same website alone cannot prove who published the file. **Stop on a mismatch.** Keep your installed copy and report the error without sharing personal data. See [Android app signing](https://developer.android.com/studio/publish/app-signing).

## Build from source

Follow the [Java and Android SDK setup](../README.md#build-from-source). Use a clean checkout for an independent build. You can run the checks below on a computer without connecting a phone.

```sh
git clone --depth 1 --branch v0.8.0 https://github.com/ezzye/BlackYT.git
cd BlackYT/android
./gradlew :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintRelease
./gradlew :app:assembleDebug :app:assembleRelease
```

Without private signing configuration, Gradle produces a debug APK and an unsigned release APK. The debug key is different from the official key. Use a separate emulator for development. Keep the official copy and library on your phone.

The Android project uses the Gradle wrapper, Google’s Maven repository, Maven Central and JitPack. A first build requires network access. The [verification record](verification-v0.8.0.json) explains the comparison of the signed and unsigned contents. Differences in the toolchain, archives and signing can change the final bytes.

## Update the offline guide

From the repository root, edit [the guide source](guide.html.in) and its images. Use Python 3.9 or newer.

```sh
python3 android/tools/package-guide.py
python3 android/tools/package-guide.py --check
```

The script embeds the local images and writes identical offline copies to `README.html`, `android/docs/native-android.html` and `website/BlackYT-Android-Guide.html`. The last file also ships as the GitHub guide. Editing this repository does not deploy the product website. Test at phone width with the network off. Check Save HTML, reopening the saved copy and the file-sharing fallback.

## Publish an update

1. Increase the Android version code and name. Build from the reviewed sources. Use the existing release key privately, keep it out of Git, and verify the signer against the previous trusted APK.
2. Check both unit test variants, release lint and a data-preserving upgrade. Record the limits of the device checks. Refresh the version, screenshots, checksums and linked verification record.
3. Name the **single signed installer** `BlackYT.apk`. Keep the APK in GitHub Releases. Keep the matching source, notices, build instructions and test results under its version tag.
4. Place the APK and `BlackYT-Android-Guide.html` together. Run `shasum -a 256 BlackYT.apk BlackYT-Android-Guide.html > SHA256SUMS.txt` on macOS or use `sha256sum` on Linux.
5. Attach those three files to a draft release for the reviewed commit. Check asset names and hashes before publishing it as Latest. Leave previous versions intact.
6. In a signed-out browser, test the [release page](https://github.com/ezzye/BlackYT/releases/latest), [direct download](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk), QR destination and guide. Recheck the downloaded bytes and signing certificate. [GitHub’s release links](https://docs.github.com/en/repositories/releasing-projects-on-github/linking-to-releases) depend on the asset name staying the same.

Corrections are welcome through [issues](https://github.com/ezzye/BlackYT/issues) or a [pull request](../../CONTRIBUTING.md).
