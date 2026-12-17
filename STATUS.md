# LumaFold • Android prototype • 17 December 2026

## Alpha 28 • Moving combat footage

[Comparison, method and screenshots](docs/Combat28.md). On an Android 16 emulator the preview masked three of four moving clips before onset in both modes, up from one per mode. Distant boxing practice was missed in both. No physical device or general accuracy validation. 155 unit tests passed, one optional live API test skipped. Verified signatures against Alpha 27 and compared model and native assets across four APKs.

## Playback controls during AI protection • Alpha 27

The opaque layer now sits above video and subtitles and below the controls. For covered full-screen video, OK toggles pause and resume. Navigating away restores normal focus behavior. Dedicated play and pause keys have separate actions. When switching from touch to D-pad, Android can use the first press for focus. Previously a cover could expire when an extraction failed. The player now checks current frames during coverage, waits up to 1.5 seconds for a fresh clear result and adapts the look-ahead sampling step to decoder delays.

### AI-only smoke tests

Android 16 x86_64 emulator, two output modes, local HTTP range source. An independent FFmpeg scene-change check found the transitions at 22.000 and 27.000 seconds in a 45-second clip of bars interrupted by a repeated kissing still. Each run used a fresh stream ID. No manual intervals, title match, TMDB, timestamps or mocked classifier responses. The production models ran in the app. The clip and raw recordings are excluded from distribution. Test clip SHA-256 `5d657140c0029bc888b2a9eb2bd656c4959d528e4807b4101b4b4adeef3ceb89`.

| Output | First masked draw while muted | Lead | Controls during cover |
| --- | ---: | ---: | --- |
| [Standard](docs/screenshots/PhoneFinal27-diag.png) | 20.027 s | 1.973 s | [Tap pause](docs/screenshots/PhoneFinal27Pause.png) · [Still paused](docs/screenshots/PhoneFinal27Hold.png) · [Tap resume](docs/screenshots/PhoneFinal27Resume.png) |
| [TV mode](docs/screenshots/TvFinal27-diag.png) | 20.186 s | 1.814 s | [OK pause](docs/screenshots/TvFinal27Pause.png) · [Still paused](docs/screenshots/TvFinal27Hold.png) · [OK resume](docs/screenshots/TvFinal27Resume.png) |

Both runs reported seven flagged samples with Kissing as the last label and three failed samples. Each recovered. [Standard before](docs/screenshots/PhoneFinal27-4.png), [during](docs/screenshots/PhoneFinal27-31.png) and [after](docs/screenshots/PhoneFinal27-36.png). [TV before](docs/screenshots/TvFinal27-4.png), [during](docs/screenshots/TvFinal27-31.png) and [after](docs/screenshots/TvFinal27-36.png).

The uninterrupted repeats recorded [19.851 s in Standard](docs/screenshots/ContinuousPhone27-diag.png) and [19.633 s in TV mode](docs/screenshots/ContinuousTv27-diag.png), respectively 2.149 and 2.367 seconds early. Each reported seven detections, three failures and recovery. The cover remained visible a little beyond the test segment.

A preliminary build exposed several frames mid-scene, and another trial under compilation load started 1.324 seconds late. The changes above address those cases. In the final four runs, checking screenshots and center-region luminance contrast in the emulator recordings showed no recurrence. This contrast check works for this particular high-contrast fixture. It cannot certify every displayed frame. Times are media positions at Android drawing callbacks, not physical display measurements. Mute was checked via player volume. There was no audio capture. The tests used synthetic touch and Android key events. They do not establish accuracy on other content, physical TVs or busy devices.

151 unit tests passed, one skipped. Release builds passed. All four APKs matched Alpha 26 signing, native libraries and model assets.


## Softer covers and release checks • Alpha 26

The [library header](docs/screenshots/Library26.png) has an Update button next to Menu. Sort directions and fallback ordering remain unchanged. GitHub Latest checks run through a unique connected WorkManager job every six hours and on overdue foreground opens. The OS can delay background work. A highlighted button works without notification permission. The former Manual only preference now uses notification-first behavior. Automatic downloads are still opt-in. Only the foreground installer handles APKs.

An isolated Android 16 test build used versionCode 24 and a 20-second initial delay against the public Alpha 25 release. With the app backgrounded, WorkManager logged SUCCESS, the notification appeared, and tapping it opened the correct update review. The six-hour cadence was tested with simulated clock values. No six-hour soak or physical TV test.

The opaque cover uses a tiny video capture, overlapping region averages and interpolation. No captured image is displayed directly. An unreadable surface keeps the cover opaque. Release waits for 350 ms of clear media time and fades out over 150 ms. Known visual intervals have a 180 ms lead at normal speed to allow for controller ticks. Muting alone does not hide the picture.

Verified the packaged Scene lab on the emulator. TV output [before](docs/screenshots/BeforeCover26.png), [during](docs/screenshots/TVCover26.png) and [after](docs/screenshots/Clear26.png) the timed cover. In Standard mode the [last visible sample](docs/screenshots/Boundary26.png) showed 13.867 seconds and the [next sample](docs/screenshots/Masked26.png) was covered. [Later sample](docs/screenshots/Standard26.png) stayed covered. Sampling cannot rule out a single exposed frame. AI detection can still miss or be late.

147 unit tests passed and one was skipped. Four release APKs passed asset, native library and signature checks against Alpha 25.

## Date added sorting • Alpha 25

Sort by Date added in either direction. Provider categories keep their existing order. A catalogue refresh requests numeric and text added, date_added, added_at and created_at fields. Supported M3U attributes include added, date-added and tvg-added. Timestamps without a zone use UTC. A previously saved local first-seen date can still be used if no provider date is available. Last modified is not an addition date. Missing dates sort after dated items. Numeric Xtream IDs break ties. Undated lists without numeric IDs can use position. These secondary keys are approximate and never get saved as dates.

On an Android 16 x86_64 emulator, Alpha 24 kept the same four undated live channels in both directions. Installed Alpha 25 over Alpha 24 and verified automatic refresh against the [local Xtream fixture](docs/sort-fixture.cjs). Reproduced the following with both sort choices. After force-stop and relaunch, ascending Movies and descending Series persisted independently.

| Synthetic case | Oldest first | Newest first |
| --- | --- | --- |
| No live dates | [1, 2, 3, 4](docs/screenshots/LiveAsc25.png) | [4, 3, 2, 1](docs/screenshots/LiveDesc25.png) |
| Movies with different dates | [Oldest to newest](docs/screenshots/MovieAsc25.png) | [Newest to oldest](docs/screenshots/MovieDesc25.png) |
| Series with identical dates | [9, 12, 101](docs/screenshots/SeriesAsc25.png) | [101, 12, 9](docs/screenshots/SeriesDesc25.png) |

142 unit tests passed, one skipped. Release builds passed for all four installers. Checked signatures, model assets and corresponding native libraries against Alpha 24. No physical TV or personal provider tested.

## In-app updates • Alpha 24

Subscriptions → App updates checks GitHub Latest. Manual only disables automatic checks. Ask is the default. Auto attempts installation over unmetered networks after opt-in and Android source approval. Checks run on library or subscription screen resume after six hours, never from the player or a background service. Failed checks do not block playback. Keep the screen open during installation. Android may require confirmation. The latest public release must follow v0.1.0-alpha.N with N equal to versionCode. Keep all four APK names and sign with the same key. Publish only once GitHub reports SHA-256 digests. The app rejects unrelated packages, signer mismatches, version mismatches and downgrades.

138 unit tests passed and one was skipped. Both release builds passed. All four APKs matched the previous signing certificate, model assets and corresponding native libraries. An Android 16 emulator running an internal updater preview opened Android source settings and successfully checked the live Alpha 23 release. Physical ARM and TV update prompts remain unverified.

### Live upgrade smoke test

An Android 16 x86_64 emulator used an internal versionCode 23 preview containing the updater. The original public Alpha 23 needs a manual upgrade. After granting source approval in Android settings, Check now found [Alpha 24 on GitHub](docs/screenshots/UpdateAvailable24.png) and picked the universal APK. The emulator reported a metered cellular connection, so the user approved the download and [Android requested installation confirmation](docs/screenshots/AndroidConfirm24.png). After confirmation, dumpsys reported versionCode 24 and installerPackageName org.lumafold.family. The synthetic library reopened, [the auto-update preference persisted](docs/screenshots/UpdateSettings24.png) and Check now reported the latest version. Silent installation on unmetered networks and physical ARM devices remains unverified.

## Earlier visual blocking • Alpha 23

When Look-ahead is enabled, seekable supported VOD can request a frame up to eight seconds ahead within buffered media. A positive sample schedules black video and mute from three seconds before its timestamp through 1.5 seconds after it. Near or late results apply immediately if still relevant. Temporary extraction failures now retry with increasing delay and leave queued blocks intact. Current scanning covers gaps. Manual seeks clear pending predictions. Previously saved preferences remain unchanged.

Android emulator, TV mode, 45-second test MP4 served via a local range endpoint. Color bars surrounded a repeated kissing still at 22–27 seconds. The fixture duration differed from provider metadata, excluding community skips. [Advance detection](docs/screenshots/Ready23.png) recovered after a failed read. [Diagnostics](docs/screenshots/Early23.png) recorded overlay visible and player volume zero at 19.96 s, 2.04 s before the test segment. The sampled lead was 6.2 s. [Black overlay](docs/screenshots/Mask23.png) and [restored video](docs/screenshots/Return23.png) were seen. Audio was checked via the player volume property. No recording or physical TV test. This one result cannot guarantee coverage for other scenes. Fast cuts, startup, seeks, low buffer, server restrictions and missed classifications may still allow exposure. Extra range reads consume data.

133 unit tests passed, one skipped. All four release APKs verified with matching signer, native libraries and model assets. Live TV is unchanged.

## Automatic video output • Alpha 22

For movies and episodes, Auto uses TV mode on devices reporting Android television UI, Leanback or the television feature. Other devices use Standard. Live channels keep their original video output. To override a misidentified box, choose Family → AI diagnostics → [Video output](docs/screenshots/Choice22.png) and select [TV mode](docs/screenshots/ChoiceFocus22.png) or Standard. Return to Auto to remove the override. Choices are stored locally for this device across playback sessions. Earlier releases only kept the choice in memory.

Verified on the Android phone emulator with synthetic VOD. [Auto selected Standard](docs/screenshots/Auto22.png). After manually selecting [TV mode](docs/screenshots/TV22.png) the current scan continued despite an initial look-ahead failure. After a force-stop and relaunch, [TV mode remained selected](docs/screenshots/Saved22.png) and both scan paths produced results. 130 unit tests passed, one skipped. TV selection policy tested with simulated inputs. Physical TV detection and ARM playback not tested here. All four release APKs have the same test signer as Alpha 21 and unchanged assets and matching native libraries.

## Smaller installers • Alpha 21

[Download dual ARM for Android TV and phones](https://github.com/moustafamagdi/LumaFold/releases/download/v0.1.0-alpha.23/LumaFold-ARM.apk) or [download universal](https://github.com/moustafamagdi/LumaFold/releases/download/v0.1.0-alpha.23/LumaFold.apk). Install one APK. Dual ARM is 98.96 MB, down 53.9% from Alpha 20. Same models and test signing certificate. [Build commands, checks, measurements and limitations](Size21.md).

## TV scan recovery • Alpha 20

During VOD, press Up then OK and open [AI diagnostics](docs/screenshots/Standard20.png). If current capture keeps failing, choose Try TV mode to switch this player session to TextureView. It may consume more resources. Use standard switches back. The switch resets scan counters, keeps the playback position and is hidden for live and detected DRM media. Watch ten seconds between checks. A rising TinyCLIP count indicates model results, not comprehensive filtering. Historical failures can coexist with successful current scans.

Current capture retries after errors. Diagnostics report surface errors separately from unsuccessful look-ahead. TFLite errors no longer prevent attempts to run the ONNX models. Initialization retries are rate limited.

Synthetic emulator test with the same video. After switching to compatibility output, look-ahead failed and [two current samples](docs/screenshots/Compatibility20.png) increased to [eleven](docs/screenshots/Recovered20.png) over approximately ten seconds. [Switching back](docs/screenshots/Back20.png) restored standard output and ahead results. 127 unit tests passed, one skipped. Debug APK v2 verified. No physical TV or real violence recognition test. The specific cause of the reported failure remains unknown.

## Playback AI diagnostics • Alpha 19

Choose [Family → AI diagnostics](docs/screenshots/Menu19.png) during a movie or episode. The menu pauses playback and shows a snapshot. Resume for ten seconds and check again. A rising TinyCLIP count means the model returned physical violence scores. No timestamps refers to the timeline only. Live TV has no visual sampling. Current and ahead count completed samples used for decisions. Failed counts unsuccessful callbacks, excluding busy or discarded work. Flagged samples may repeat and do not count skipped scenes. Counters and peak scores span this playback, including seeks and setting changes. No images or reports are saved by this feature.

On an Android emulator with synthetic color bars, TinyCLIP rose from [4 samples](docs/screenshots/Scan19.png) to [13 samples](docs/screenshots/Again19.png) with zero flags. [Physical violence](docs/screenshots/Levels19.png) changed from Standard to [Sensitive](docs/screenshots/Sensitive19.png), lowering the [margin threshold](docs/screenshots/Threshold19.png) from 0.035 to 0.015. Scores are relative image similarities, not probabilities. Brief action may fall between samples or score below threshold. Sensitive may cause false positives. No real fight sequence or physical TV tested. 125 unit tests passed, one skipped. Debug APK v2 verified.

## Provider category order • Alpha 18

After updating, choose Menu → Refresh library once. [Live TV](docs/screenshots/Live18.png), [Movies](docs/screenshots/Movies18.png) and [Series](docs/screenshots/Series18.png) each follow their Xtream category list. Shortcuts such as Continue watching stay above provider groups. Sort changes only the grid. Empty and filtered groups are omitted. Identical group titles within a type still share one group. Without a category list, named groups retain first-appearance order.

Tested on the Android emulator with synthetic category IDs 94, 2, 15 and streams supplied in reverse group order. Checked the stored ranks and the three screens. [Reversing date order](docs/screenshots/Sorted18.png) kept group order intact. [Selecting the second group](docs/screenshots/Arabic18.png) showed its own movies. 122 unit tests passed, one skipped. Debug APK v2 signature verified.

## Grid search and Family remote access • Alpha 17

[Opening search](docs/screenshots/Search17.png) keeps the category browser visible. Switch between [movie](docs/screenshots/Results17.png) and [live](docs/screenshots/LiveHits17.png) matches on the left. Search retains the existing limit of 60 results per type. Sort applies to those results. [Close](docs/screenshots/Closed17.png) restores the browsing group. Verified a [single match](docs/screenshots/Hit17.png), [detail](docs/screenshots/Movie17.png), [Back](docs/screenshots/Return17.png) and [Clear](docs/screenshots/Clear17.png) with a compact emulator layout.

During a movie or episode, press [Up](docs/screenshots/Badge17.png) from full screen, then [OK](docs/screenshots/Menu17.png). Down or Back cancels the selection. The old full-screen Up shortcut to tracks has moved to Audio/Subtitles. Live TV keeps channel switching on Up. With controls visible, Up selects Family. The [Family button](docs/screenshots/Row17.png) in the playback row also opens the [menu](docs/screenshots/RowMenu17.png). These paths work without scene timestamps. A missing timeline does not indicate safe content.

Android emulator with synthetic data and D-pad key events, no physical TV tested. 119 unit tests passed, one skipped. APK v2 signature verified.

## Sorting and TV performance • Alpha 16

Choose Menu → Refresh library once after upgrading. Use Sort above the groups to set each section's order. [Details, measured performance and limitations](TV16.md).

## Category browsing and TV controls • Alpha 15

[Live TV](docs/screenshots/Live15.png), [Movies](docs/screenshots/Movies15.png) and [Series](docs/screenshots/Series15.png) now share the Categories layout. Choose a group on the left, then move right to browse its grid. The separate Categories tab is retired. Search and Guide keep their dedicated views.

With playback controls visible, press Up to [highlight Family](docs/screenshots/Remote15.png), then OK to [open the menu](docs/screenshots/Family15.png) even without timestamps. Down or Back returns to controls. Menu opens Family directly.

Android emulator with synthetic data, no physical TV tested. Verified touch tab changes, series detail and resume, [D-pad grid navigation](docs/screenshots/Grid15.png), [Continue watching](docs/screenshots/Continue15.png), search and Back, and Family focus retained through a four-second wait before OK. Unit tests passed 112, skipped 1, failed 0. Debug APK signature verified with v2.

## Interface update • Alpha 14

[Screen review and emulator captures](UX14.md). Search and Menu stay in the library header. Choose Menu → Settings → Family to adjust automatic filtering, category sensitivity and look-ahead before playback. The subscription switcher is available through the brand or Menu. English UI, landscape. 112 tests passed, 1 skipped. Android debug APK verified with v2 signing.

## Visual categories • Alpha 13

Play a movie or episode, tap the screen, then Family → Filter categories. Tap or press OK to cycle Standard, Sensitive and Off. Changes are global and persist. Profanity, fear and drugs are on/off only. Explicit sex and nudity share a category. Community sex, nudity, language, violence, drugs and fear entries respect the corresponding switches. Manual scenes always retain their chosen action. Distinct classifiers can overlap, so turning off blood does not turn off wounds or graphic violence. AI detections use temporary masking and mute, not guessed skips. Sensitive increases false alarms. Possible killing is experimental visual similarity and cannot determine intent or death.

[Controls](docs/screenshots/Filters13.png) • [Settings](docs/screenshots/Change13.png) • [More categories](docs/screenshots/More13.png) • [Block](docs/screenshots/Mask13.png) • [Kissing detection](docs/screenshots/Evidence13.png). Emulator ran NSFW, Nano and TinyCLIP. Look-ahead measured +2.4 s on a synthetic test. A 45 s test using a repeated still of a kiss triggered a visual block and showed Kissing. Mock provider duration intentionally differed from the clip so community skips did not drive this result. Off persisted after force stop. 112 JVM tests passed, 1 skipped. No physical device, real film benchmark or positive partial nudity or killing test. Extra models increase CPU, memory and package size.

## Look-ahead • Alpha 12

Automatic when enabled for seekable buffered MP4, MKV, MOV, M4V, WebM URLs and compatible local documents. Family → Disable look-ahead keeps reactive scanning. A second reader requests ranges from the same origin and may increase traffic or compete with limited IPTV connections. No external AI service. Live streams excluded. Unsupported extraction, missing range responses and slow reads can prevent advance coverage.

Targets a frame near +3 seconds. A score of 0.90 or more schedules cover and mute from one second before the requested position until 1.5 seconds after it. This is sampled approximate detection, not a guaranteed clean feed. The first seconds, seeks and short scenes may be missed. Ahead indicates requested timestamp minus player position when the result arrived, not the actual decoded frame PTS.

[Emulator](docs/screenshots/Ahead12.png) and [after seeking](docs/screenshots/Seek12.png) showed +2.8 seconds with a synthetic MP4 served over local HTTP. A server returning 200 instead of 206 used current-frame scanning. 108 tests passed and 1 skipped. Blocking windows tested using synthetic scores, no actual sensitive footage or live subscription tested.

## Subscriptions and touch playback • Alpha 11

Launch opens the last configured library and uses the existing profile. The PIN-protected profile picker still applies. Tap LumaFold ▾ or back out of the library to [Subscriptions](docs/screenshots/Manage11.png). Add or edit Xtream/M3U accounts. Select a saved entry and save in Settings to switch. Inactive account copies use Android Keystore encryption. Existing local catalogue, history and profiles are shared across sources. Wait for refresh when switching. This is not provider isolation. Tools are under More tools.

Tap video to reveal [controls](docs/screenshots/Controls11.png). Tap the timebar or use ±10 seconds on seekable video. The Family badge hides after four seconds and returns on pause, interaction or new warnings. Filtering continues when hidden.

106 tests passed, one skipped. Emulator with synthetic media verified [cold launch](docs/screenshots/Launch11.png), manager return, empty add form, [hidden badge](docs/screenshots/Hidden11.png), [pause](docs/screenshots/Pause11.png), resume, ±10 seconds and timebar seeking. Fixed a blank return screen and rechecked navigation. No physical device, protected profile or multi-provider switch test.

## Automatic family filtering • Alpha 10

Press Play. Family → Disable filters everywhere persists across restarts. Family Report can turn off community skips for one movie or restore them. Automatic filtering may skip unrelated material and can miss scenes. No title is certified safe.

* Xtream movies use provider metadata and a local ID index at playback. 376 movies have community records, 363 have at least one skip candidate. 1,555 intervals are short enough for consideration, 53 longer intervals only warn. Manual plans take priority. Provider duration must agree with playback within two seconds. This cannot verify the original cut. Lookup can finish after playback starts.
* VODU ratings cover 7,216 movie and 4,613 series title/year records, not episode timestamps. Ambiguous titles are ignored. Title-only matches are approximate. No new episode skip feed.
* Movies and episodes sample the rendered surface locally every 650 ms when possible. A model score of 0.90 or above triggers a temporary black overlay and mute for 1.5 seconds, refreshed on further detections. Reactive only. Initial frames may show. Protected surfaces, devices and performance can limit scanning. No frames saved or uploaded. Active English and Arabic text cues matching a small word list trigger a mute up to 4.5 seconds or until cues change. No audio analysis. Live TV excluded from these automatic checks.
* Emulator, synthetic sources only. [Movie without a saved plan](docs/screenshots/Final10.png), [preview](docs/screenshots/Times10.png), [position after jump](docs/screenshots/Jump10.png), [series test](docs/screenshots/Narcos10.png), [persisted off](docs/screenshots/Persist10.png). 106 JVM tests passed, 1 skipped. No real explicit footage, accuracy benchmark or physical TV test. Synthetic Titanic metadata gave three intervals and preview of the first jumped to approximately 5049 seconds. Mock Narcos S1E1 showed series rating and scanning with no intervals. Earlier results below are historical.

## Previous Auto Skip • Alpha 9

Movies → More info → Family Report → Check content warnings. Review the movie, year and timestamps against your copy before enabling. The offline VideoSkip index via CleanStream has 1,555 intervals across 363 films, including 361 with local TMDB mappings. Optional online ratings can be requested with the checkbox. A saved MediaBleach key also enables network checks. On a local miss the existing online lookup runs.

No reference cut is supplied. Auto Skip needs explicit confirmation and a valid provider duration. A playback duration difference over two seconds disables jumps. Equal duration cannot verify alignment. Family → Preview skip starts five seconds before a saved boundary. Disable filters before preview if reviewing original content privately. Coverage is partial.

102 tests passed, 1 FamilyApiTest skipped. Android emulator with synthetic 11,193 s MP4, TMDB 597, no film footage. Previewed intervals 1, 3, 2 separately. Player positions after the jumps were 5050394, 5529323 and 5443225 ms. See [confirmation](docs/screenshots/Confirm9.png), [preview menu](docs/screenshots/Menu9.png), [first](docs/screenshots/After9.png), [third](docs/screenshots/Second9.png) and [all three](docs/screenshots/All9.png). Rebuilt and rechecked confirmation after wording and optional online rating control changes. Real IPTV alignment remains untested.

## Previous Auto Skip • Alpha 8

Movies → More info → Family Report → Check content warnings. When complete MovieHavenDB intervals exist, tap Enable Auto Skip for this movie. Verify the title and cut, confirm and start playback. Turn off in the same report. No matching intervals? Use Family during playback to add a manual Skip. Age ratings and MediaBleach category summaries cannot supply boundaries.

The local plan is tied to stream URL and title. Local intervals override overlapping community rows. Player runtime must match within two seconds. The default community padding is 350 ms each side unless customized. Intervals longer than 180 seconds including padding fall back to warnings. Confirming a plan cannot guarantee accurate timing. No external skips for live TV. Manual JSON exports exclude community records.

Verified on Android 36 with a synthetic 6000-second test pattern and fixture movie identifiers. A live MovieHavenDB response provided the 10.5–12.8 s sample via provider IMDb ID after Wikidata failed. This verifies playback mechanics only. The actual film was not tested. [Confirmation](docs/screenshots/Confirm8.png) · [Before](docs/screenshots/During8.png) · [Covered seek](docs/screenshots/Seek8.png) · [Playback restored](docs/screenshots/Resumed8.png).

## Family Report

Open Family Report on the home screen or next to Play in movie details. Check or enter a numeric TMDB movie ID, tap Check content warnings and scroll down. This sends public IDs on demand only. No IPTV credentials, stream URLs or account data are sent to warning providers. Queries can reveal the title and IP address to each service. Movie reports only. No guarantee of complete coverage. The home screen lookup is read-only. Movie details can enable confirmed skips.

- [Wikidata](https://query.wikidata.org/) maps P4947 to IMDb P345 and US classification P1657. CC0. Missing or ambiguous records may prevent lookup.
- [MovieHavenDB](https://github.com/arman-kh/MovieHavenDB) via GitHub Contents API. Community times by arman-kh, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), reformatted as seconds. One file at review time. Unverified. Confirm the version before enabling automatic skips.
- [MediaBleach](https://mediableach.com/api-keys) optional personal noncommercial key for content categories, occurrence counts and severity. Request via email and project name there, scroll down in Family Report, choose MediaBleach API key, save, then check again. Stored with Android Keystore. Remove via the same dialog. No bundled key or redistribution. Metadata via TMDB and IMDb. This product uses the TMDB API but is not endorsed or certified by TMDB.

[Try API](docs/screenshots/Try7.png) • [Finding Nemo](docs/screenshots/Scene7.png) • [Titanic](docs/screenshots/Titanic7.png). Live checks on Android 36 and JVM for IDs 12 and 597. Titanic had no scene record. MediaBleach returned 401 without a key, trigger parsing tested with synthetic JSON only. To repeat JVM live tests set LUMAFOLD_API_TEST=1 and run :app:testDebugUnitTest --rerun-tasks.

## Series Diagnostics

Series → Watch → Series Diagnostics. This requests get_series_info directly from the configured provider and masks sensitive fields before display. Copy JSON copies the report. Use Save JSON for large responses. The displayed preview is capped at 24,000 characters. Review before sending. Online warnings are available separately in Family Report.

[Series details](docs/screenshots/SeriesDetails6.png) · [Synthetic response](docs/screenshots/SeriesReport6.png) · [Episode and copy confirmation](docs/screenshots/Episode6.png)

## Movie Diagnostics

Open Movies, select More info on a movie, then Movie Diagnostics. Copy JSON copies the masked response. Save JSON exports it through the Android file picker. Refresh requests details again. Review before sharing. No automatic upload.

This is the selected Xtream get_vod_info JSON, including unrecognized and nested fields. It excludes HTTP headers, request parameters, the separate library listing and external TMDB enrichment. Known secrets, contact details and URLs are masked on a best-effort basis. Unusual provider fields may still contain private information. If a provider omits IMDb IDs, ratings or other fields, the report cannot supply them.

[Details](docs/screenshots/Details5.png) · [Diagnostics](docs/screenshots/Diagnostics5.png) · [Copy confirmation](docs/screenshots/Copy5.png) · [Synthetic export](example-movie-diagnostics.json). Verified on the Android 36 emulator with a local mock provider. Example IDs and ratings are fictional.

## Touch navigation

Tap Live TV, Movies or Series in the top bar. Swipe the top bar sideways to reach more tools. Swipe up through groups and sideways within a row. Tap a title to open it or resume watching. Hold supported cards for options. The Android 36 phone emulator at 1280×576 switched tabs by touch and D-pad, scrolled and played a generated clip from a local synthetic Xtream library. Physical TV testing remains pending.

![Movies](docs/screenshots/Movies4.png)

## Edit a saved subscription

Choose **Edit subscription** on the launcher, scroll to Password, tap Clear, enter the correct password, test and save. The error screen also supports touchscreen retry and settings. Tested on an Android 36 emulator using a simulated connection failure. Retry produced another request and settings reopened. Missing category endpoints are now optional on HTTP 404, 405 or 501. Provider-specific 404 responses remain unverified.

## Start here

Use a test device with Android 10 or newer. Run `adb install -r LumaFold.apk` or sideload the APK. Each test build declares handheld and Leanback launchers. Select Scene lab. This generated 40-second pattern contains a tone. Expect a jump from 5 to 10 seconds, black and mute from 14 to 19, then mute from 24 to 28. No external account needed. Partial coverage never guarantees safety.

Tap Family or press remote Menu. Mark start, resume, then mark end and edit. Choose action, category and severity. Save, then resume with the player controls. Select a saved row to edit, preview from two seconds before its saved boundary or delete. Disable filters for unobstructed preview. Offset applies to one exact URL, padding to both ends globally. Off lasts within the player activity. The counter counts consecutive groups of actions. Orange bars indicate skips and mint covers all other actions. English setup: select IPTV Library, enter Xtream server URL with scheme and port, username and password. Leave category filter blank. Scroll to Test connection, then Save. [Setup](docs/screenshots/Setup.png) · [Form](docs/screenshots/Form.png) · [Local mock response](docs/screenshots/Result.png) · [Mock channel](docs/screenshots/AfterSave.png). Tested on Android 36 at 1280×576 with synthetic credentials. Direct file playback uses Android's document picker. Local M3U lists accept HTTPS entries only, up to 50,000 lines. Use the library for remote playlists and Xtream.

**Test data only.** New Xtream password saves use Android Keystore AES-GCM. Save again to replace a legacy plaintext password. Stream URLs can also contain secrets in Room and caches. HTTP traffic remains possible. LAN setup panel disabled. Do not enter private credentials, enable phone setup on untrusted networks or open unknown lists. No backup or added analytics. Online checks transmit public movie identifiers on request. OkHttp basic logging switched off. Other logging, redirects, server metadata, remote posters, trailers, dependency vulnerabilities and database tampering need review. Debug builds are inspectable. No production signing key supplied.

## Build and evidence

JDK 17, SDK platform and Build Tools 36, Gradle 8.11.1, AGP 8.9.1. Set ANDROID_HOME and JAVA_HOME. On Windows run `gradlew.bat :app:assembleDebug :app:testDebugUnitTest`. Output app/build/outputs/apk/debug/app-debug.apk. Network needed for uncached build dependencies. Local Gradle 8.11.1 used here. APK v2 verified. Universal release APK SHA256 CF48CA642D292170CB6FF8AC8409F12125784A45412B84532ABEE2E4332627F9.

100 JVM tests passed and one optional network test was skipped, including seven new SceneTest methods for timing, fallback, effects, merging, missing ends and 10,000 M3U items. See tests.csv and build-result.txt. Android 36 x86_64 handheld emulator cold launch, lab playback, Menu key, interval save at 20629–25629 ms, force-stop and D-pad Down/Center relaunch with four rows observed. PNGs document these steps. Skip.png shows 10.333 s and one action, Mask.png black, Restored.png 20.400 s. No audio output on emulator. Exact frame leakage and volume restoration need physical measurement.

## Design and JSON v1

Kotlin Entry launches the upstream PlayerActivity using its ad hoc channel interface. Family binds to each URL after Media3 preparation. Listener events, discontinuities and a 90 ms main-thread check drive pure Scenes.kt evaluation. Events can arrive late. A seek target latch suppresses retries. Unsupported skip falls back to cover and mute. Unknown duration, missing end, more than 2 s duration difference or over 180 s padded interval gives warning only. Duration is a coarse check. A reused URL with a similar runtime can select the wrong cut. Rotating URLs lose matches. Avoid live timestamp reuse. No automatic title resolver. App-private preferences store edits under a deterministic URL UUID. There is no general remote provider registry yet.

Export and import from Family via system picker. UTF-8 JSON array for the current title only. Example `[[5000,10000,0,"Other",3,40000]]`. Each row in order contains start inclusive ms, end exclusive ms (0 for unknown), action index (0 skip, 1 mute, 2 hide, 3 both, 4 warn), category text up to 60 characters, severity 1–5, reference duration ms (0 unknown). Times 0–86400000. Import up to 2000 rows and 512000 characters. Confirm matching title, episode and edition before replacing all rows. Export before replacing. Offset, padding, IDs and provenance are absent. Only use your own or permitted data. Severity is descriptive. Category labels can change when editing after a locale switch.

## Roadmap and outstanding acceptance tests

1. Encrypt credentials and credential-bearing URLs using Android Keystore, restrict LAN setup and HTTP, audit logs and dependencies. Test disposable provider login, XMLTV, favorites, series transitions, history, seeking, track changes and catch-up. Library code inherited, no real provider verified.
2. Test Android TV and Google TV remotes including devices without Menu, RTL, low RAM, speed, stalled seeks, background recovery, rapid switching, volume and mask restoration, file picker and JSON round trips. Add scheduled Media3 messages and stronger live/version guards. Test malformed imports and loss of storage.
3. Add PIN, strict mode, profile/category rules, ask before skip, full translation, coverage details before playback, original library artwork throughout and manual media matching.
4. Add versioned provider records, overrides, offline subtitle dictionaries, permitted API adapters with timeout, deduplication, 429 backoff and expiration. Repeat benchmark with authorized data. No paid services or infrastructure provisioned.

Upstream README and docs describe the original project. This file takes precedence for this fork.
