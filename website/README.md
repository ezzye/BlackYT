# BlackYT product website

Public product site: https://blackyt.streamit2.me/

Buildless static site. `index.html` contains the page, styling and small guide-sharing enhancement. It works without a JavaScript framework. Assets are local so the promo does not load a third-party video player; it is fetched only when the visitor starts it.

## Edit and preview

From the repository root, edit `website/index.html`, then run `python3 -m http.server 8000 --directory website` and open http://localhost:8000/. Keep the Android-only statement, accurate current release filename and version, install instructions, GPL/source links, lawful-use disclaimer and privacy qualifications.

The promo is the approved `BlackYT-Stay-in-the-Flow-FIXED-v3.mp4`. Preserve its credits. Captions are in `assets/flow-captions.vtt`. Screenshot captions identify earlier-version previews. The offline installation guide is a complete local HTML file downloaded from the signed app release; refresh it with the [guide generator](../android/docs/RELEASE.md#update-the-offline-guide).

## Publish

The managed Sites checkout uses `dist/` and retains its identity in `.openai/hosting.json`; this public folder mirrors the contents of that `dist/` directory. Copy edits back into the existing managed checkout before publishing. Use the installed Sites skill and source-workflow helper to commit/push, package and save the exact source state before deploying a version. Never create a replacement Site or change the project ID for normal updates. Custom-domain DNS is managed in the existing streamit2.me Route53 hosted zone; preserve unrelated records and mail settings.

In this source version the download buttons use the [signed GitHub APK](https://github.com/ezzye/BlackYT/releases/latest/download/BlackYT.apk) and [release notes](https://github.com/ezzye/BlackYT/releases/latest). There is no need to put a new APK in Git. The v0.8.0 installer is 7,262,045 bytes (code 79). Check the [hashes and signing certificate](../android/docs/RELEASE.md). Confirm the deployed site separately before identifying its download as current.

No browser analytics, advertising script, external font, signup or cloud library is added by this static page. Hosting providers still process ordinary network requests.
