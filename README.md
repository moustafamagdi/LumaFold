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

Install Alpha 24 or later once by hand. Open **Subscriptions → App updates** and select **Auto-update on unmetered networks**. Allow Android to install apps from LumaFold when prompted. Return to the app and keep it open during the download. Installation closes the app. Android may still require confirmation.

By default LumaFold asks before downloading. It checks GitHub Latest when you open or return to the library or subscriptions, at most once every six hours after a successful check. **Check now** bypasses the wait. **Manual only** disables automatic checks. No checks run while the app is closed.

## Family controls

| During playback | Choose your filters |
| :---: | :---: |
| ![Playback controls with Family access](docs/screenshots/Row17.png) | ![Category settings and filter levels](docs/screenshots/Levels19.png) |

- **Automatic skip** uses known scene intervals when the movie and timing match.
- **On-device scanning** can cover the picture and mute audio. Look-ahead samples up to eight seconds ahead on supported, buffered movies and episodes. It can use extra data.
- **Manual corrections** let you mark a start and end, choose an action and save it for next time. Share custom intervals through JSON.

> **Partial coverage only.** A scene can be missed or appear before protection starts. “No timestamps” means no timed data was found. “Scan unavailable” means visual detection is unavailable. Neither indicates that a title is safe.

## Before you test

These alpha builds use a test signing certificate. Use a trusted test source and HTTPS where possible. Stream URLs may contain credentials and remain in local caches. Saved subscriptions share library history. Visual inference runs on the device. Online content checks may send public title identifiers to data providers.

## Project resources

[Build and test](STATUS.md#build-and-evidence) · [APK variants](Size21.md) · [Scene JSON](STATUS.md#design-and-json-v1) · [Research](Research.md) · [Test evidence and limitations](STATUS.md)

Built with Kotlin, Compose and Media3. LumaFold adapts [SERFF/iptv-app](https://github.com/SERFF/iptv-app/tree/47052277b56fcf57791749f7b61bbdd0e82a0e09) under the [Apache 2.0 license](LICENSE). See [upstream documentation](UPSTREAM.md) and [third-party research and credits](Research.md).
