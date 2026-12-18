# Verify Blackbird Radio Club 0.8.2

[Install on your phone](../../docs/INSTALL.md) · [GitHub release](https://github.com/ezzye/BlackYT/releases/tag/v0.8.2) · [Store verification](https://apps.streamit2.me/blackbird-radio-club/#verify) · [Test record](verification-v0.8.2.json)

GitHub and Unsigned Media Apps distribute the **same signed APK**. This page covers build 82 only. Compare every value with the release you actually downloaded.

Build 82 adds [Find live track](../../docs/MUSIC-RADAR.md#find-live-track). A preliminary build 81 stayed private after a live BBC Sounds test exposed a date in the artist field. [See the device and build checks](../../docs/HISTORY.md#what-was-checked). The earlier Play Protect screenshot applies only to 0.8.1.

## Check the APK

| Property | BRC 0.8.2 |
| --- | --- |
| GitHub | [Blackbird-Radio-Club-0.8.2.apk](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/Blackbird-Radio-Club-0.8.2.apk) |
| Unsigned Media Apps | [uk.blackyt.app_82.apk](https://apps.streamit2.me/fdroid/repo/uk.blackyt.app_82.apk) |
| Package | `uk.blackyt.app` |
| Android | 8.0 (API 26) or newer · target API 36 |
| Version | `0.8.2` · versionCode `82` |
| Length | 7,274,029 bytes |
| APK SHA-256 | `2624403b0dd1779bc13701ee1328c82895ec5bf8c278f4584c8e181d5288fcfa` |
| Signing certificate SHA-256 | `6a475af54a417cdcf425f38bd599227d29b6cd8d4e31ddc1346fe00d475bacf8` |
| Android source revision | [d21611a8cc747ffdb28eadead328507948667ec1](https://github.com/ezzye/BlackYT/commit/d21611a8cc747ffdb28eadead328507948667ec1) |

The store URL ends with the package ID and build number. The browser normally saves the file as **Blackbird-Radio-Club-0.8.2.apk**. GitHub also provides `BlackYT.apk` and `BlackYT-Android-Guide.html` so previous download links keep working. They contain the same bytes as the current APK and illustrated guide respectively. You only need one installer.

### Check the download

Use [SHA256SUMS.txt](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/SHA256SUMS.txt) and the [publisher’s file details](https://brc.streamit2.me/#verify). Run the appropriate command in the download folder.

| Platform | Command |
| --- | --- |
| Windows PowerShell | `Get-FileHash -Algorithm SHA256 .\Blackbird-Radio-Club-0.8.2.apk` |
| macOS | `shasum -a 256 Blackbird-Radio-Club-0.8.2.apk` |
| Linux | `sha256sum Blackbird-Radio-Club-0.8.2.apk` |

### Check the signer

With [Android SDK Build Tools](https://developer.android.com/tools/apksigner) on your path, run

```sh
apksigner verify --verbose --print-certs Blackbird-Radio-Club-0.8.2.apk
aapt dump badging Blackbird-Radio-Club-0.8.2.apk
```

Check the SHA-256 **certificate** digest and package against the table. The original certificate still carries the earlier project name. The previous [0.8.1 build 80 record](verification-v0.8.1.json) lists the same signer. The [F-Droid repository fingerprint](../../docs/INSTALL.md#f-droid-updates) authenticates the catalogue and is a different value.

**Stop on any mismatch, failed check or harmful-app warning.** Keep Play Protect on. The file digest identifies these exact bytes. The certificate identifies the signer. Neither proves a file is safe on every device. [What the two warnings mean](../../docs/INSTALL.md#chrome-and-play-protect)

## Build from source

The [full GitHub tag](https://github.com/ezzye/BlackYT/tree/v0.8.2) includes the website, documentation, Android project and older prototypes. All 154 files from the standalone Android revision are present unchanged under `android/`, alongside extra documentation and tools. The [Android licence](../LICENSE), [notices](../NOTICE) and [privacy statement](../PRIVACY.md) travel with that source.

Use JDK 17, Android SDK Platform 36, Build Tools 35.0.0 and the included Gradle 8.13 wrapper. Set `ANDROID_HOME` to your SDK. The first build needs the repositories declared in [settings.gradle](../settings.gradle). No release key or API key is required.

For normal development start at the repository root. On Windows use `gradlew.bat`.

```sh
cd android
./gradlew --no-daemon :app:testDebugUnitTest :app:testReleaseUnitTest :app:lintRelease
./gradlew --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease
```

Use a separate test device or emulator for the debug build. The release task outputs an **unsigned** APK in `app/build/outputs/apk/release/`. Never replace an installed production library with a debug build. [Device testing notes](../../CONTRIBUTING.md#testing-on-android)

## Reproduce the store build

The Android build records its Git revision inside `META-INF/version-control-info.textproto`. A build in the combined repository’s subdirectory or an extracted ZIP can produce different metadata. Use the original Android revision as the root of its own Git checkout for a byte comparison. Both the GitHub project history and the [store’s standalone source repository](https://apps.streamit2.me/source/) include that exact commit.

```sh
git clone --no-checkout https://github.com/ezzye/BlackYT.git brc-source
cd brc-source
git switch --detach d21611a8cc747ffdb28eadead328507948667ec1
./gradlew --no-daemon :app:assembleRelease
```

Alternatively, download [the Git bundle](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/BlackbirdRadioClub-0.8.2.bundle), check its digest and clone that file with `git clone BlackbirdRadioClub-0.8.2.bundle brc-source`. Check that `git rev-parse HEAD` returns the revision above. The [standalone ZIP](https://github.com/ezzye/BlackYT/releases/download/v0.8.2/BlackbirdRadioClub-0.8.2.zip) is convenient for inspection but omits the Git history.

The unsigned APK’s expected SHA-256 is `6c8da396711b0d074c400376480e52e6c89442dc22fa28d6531c1faee686c04e`. The [published reproduction result](https://apps.streamit2.me/source/reproducible-0.8.2.json) records both hashes.

To compare it with the signed store download, place the verified APK in the parent directory of `brc-source`. With F-Droid’s `fdroidserver` 2.4.6 installed in your Python environment and `apksigner` on your path, run the following in `brc-source`. This uses the existing public signature for verification. It needs no private signing material.

```sh
python3 - <<'PY'
from pathlib import Path
from tempfile import TemporaryDirectory
from fdroidserver import apksigcopier
import hashlib, subprocess

signed = Path("../Blackbird-Radio-Club-0.8.2.apk")
built = Path("app/build/outputs/apk/release/app-release-unsigned.apk")
expected = "2624403b0dd1779bc13701ee1328c82895ec5bf8c278f4584c8e181d5288fcfa"
if hashlib.sha256(signed.read_bytes()).hexdigest() != expected:
    raise SystemExit("Wrong reference APK")
subprocess.run(["apksigner", "verify", str(signed)], check=True)
with TemporaryDirectory() as folder:
    check = Path(folder) / "comparison.apk"
    apksigcopier.do_copy(str(signed), str(built), str(check),
                         v1_only=None, exclude=apksigcopier.exclude_meta)
    subprocess.run(["apksigner", "verify", str(check)], check=True)
    if check.read_bytes() != signed.read_bytes():
        raise SystemExit("The files differ")
    print("Exact match", expected)
PY
```

## Update the offline guide

Edit [the guide template](../../website/guide-source/guide.html) and [the website](../../website/index.html) together. Use the [website checklist](../../website/README.md). From the full repository root, run

```sh
python3 android/tools/package-guide.py
python3 android/tools/package-guide.py --check
```

The command uses the website generator, checks the app version, installer, file hash and signer, and keeps the root and Android HTML copies identical. The old website guide path redirects to the current one. Release downloads under both guide names contain the full standalone document.

## Publish an update

1. Verify the package, higher build number, original signing identity, matching source and both signed store indexes. Never expose keys, credentials or private device logs.
2. Test fresh installation and in-place update on suitable test devices. Check saved data and record what actually ran. Keep Play Protect results specific to the file and test date.
3. Publish the verified store file unchanged. Keep old download names available as identical copies. Refresh the illustrated guide, source files, verification record and checksums.
4. Check the release tag and source revision independently. Download each asset without a GitHub login. Compare hashes, verify the APK signature and test the guide offline. A GitHub release does not deploy the website or publish a new F-Droid catalogue.
