![LumaFold — Family controls for your IPTV](docs/brand/lumafold.svg)

<div align="center">

**[Download for Android TV & phones](https://github.com/moustafamagdi/LumaFold/releases/latest/download/LumaFold-ARM.apk)**　 · 　[All installers](https://github.com/moustafamagdi/LumaFold/releases/latest)　 · 　[Quick start](#get-started)　 · 　[دليل الاستخدام بالعربي](docs/ar.md)

</div>

Watch live channels, movies and series from your own Xtream or M3U subscription. Choose which scenes to skip, hide or mute, and adjust the filters from your remote or touchscreen.

| Browse your library | Explore a movie |
| :---: | :---: |
| ![TV channel grid with a selected channel](docs/screenshots/Universal21.png) | ![Movie details and playback options](docs/screenshots/Movie17.png) |

## Download

**Android 10+**　·　[Latest release notes](https://github.com/moustafamagdi/LumaFold/releases/latest)　·　[Verify your download](https://github.com/moustafamagdi/LumaFold/releases/latest/download/SHA256SUMS.txt)

Install **one** APK. The dual ARM version covers both 32-bit and 64-bit Android, including TV boxes with a 64-bit processor running a 32-bit OS.

| Download | Choose this for | Size |
| :--- | :--- | ---: |
| **[ARM · 32 + 64 bit](https://github.com/moustafamagdi/LumaFold/releases/latest/download/LumaFold-ARM.apk)** | **Most Android TVs, TV boxes and phones** | 99 MB |
| [ARM64](https://github.com/moustafamagdi/LumaFold/releases/latest/download/LumaFold-arm64.apk) | Android running arm64-v8a | 83 MB |
| [ARM32](https://github.com/moustafamagdi/LumaFold/releases/latest/download/LumaFold-arm32.apk) | Android running armeabi-v7a | 77 MB |
| [Universal](https://github.com/moustafamagdi/LumaFold/releases/latest/download/LumaFold.apk) | Unknown architecture, x86 or x86_64 | 152 MB |

All four builds include the same detection models. To update, install over the previous LumaFold test build without uninstalling first.

## Get started

1. Open **Subscriptions** and enter an authorized test account or M3U playlist. LumaFold includes no channels or subscriptions.
2. Pick a movie or episode. Tap **Family**, or show the controls and press **↑** then **OK** on the remote.
3. Open **Filter categories** to choose what to filter. Check **AI diagnostics** for scan activity. If scanning is unavailable on your TV, try **Video output → TV mode**.
4. To edit your account, select **LumaFold ▾** or press Back from the library. The app reopens your last library on launch.

## App updates

Select **Update** beside **Menu** in the library. **Check now** checks GitHub immediately. Starting with Alpha 26, Android schedules background checks every six hours when connected. Battery limits and network availability can delay checks. Allow notifications to get a system alert for a new version. A highlighted Update button also appears in the library.

Checks are always on. Downloads require confirmation by default. To opt into automatic installation attempts on unmetered networks, choose **Auto-update on unmetered networks**. Keep the app open while downloading. Android may request confirmation. Installation closes the app.

## Family controls

| During playback | Choose your filters |
| :---: | :---: |
| ![Playback controls with Family access](docs/screenshots/Row17.png) | ![Category settings and filter levels](docs/screenshots/Levels19.png) |

- **Automatic skip** uses known scene intervals when the movie and timing match.
- **On-device scanning** can cover the picture and mute audio. An opaque, heavily blurred color field hides detail. Short gaps of up to 350 ms stay covered to reduce flicker. Look-ahead samples up to eight seconds ahead on supported, buffered movies and episodes. It can use extra data.
- **Manual corrections** let you mark a start and end, choose an action and save it for next time. Share custom intervals through JSON.

> **Partial coverage only.** A scene can be missed or appear before protection starts. “No timestamps” means no timed data was found. “Scan unavailable” means visual detection is unavailable. Neither indicates that a title is safe.

While the picture is covered, tap to show **Pause** and **Play**. With a remote, press **OK** from the covered video with controls hidden, then **OK** again to resume. You can also use the dedicated media keys.

## Before you test

These alpha builds use a test signing certificate. Use a trusted test source and HTTPS where possible. Stream URLs may contain credentials and remain in local caches. Saved subscriptions share library history. Visual inference runs on the device. Online content checks may send public title identifiers to data providers.

## Project resources

[Build and test](STATUS.md#build-and-evidence) · [APK variants](Size21.md) · [Scene JSON](STATUS.md#design-and-json-v1) · [Research](Research.md) · [Test evidence and limitations](STATUS.md)

Built with Kotlin, Compose and Media3. LumaFold adapts [SERFF/iptv-app](https://github.com/SERFF/iptv-app/tree/47052277b56fcf57791749f7b61bbdd0e82a0e09) under the [Apache 2.0 license](LICENSE). See [upstream documentation](UPSTREAM.md) and [third-party research and credits](Research.md).
