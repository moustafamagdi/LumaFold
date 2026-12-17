# Moving combat footage • Alpha 28

The app still classifies sampled frames independently. There is no new temporal model. This is a small development check using clips seen during tuning. It cannot estimate real-world accuracy or false positives.

## Results

| Clip onset | Alpha 27 Standard | Alpha 28 Standard | Alpha 27 TV | Alpha 28 TV |
| --- | --- | --- | --- | --- |
| Boxing at 22 s | 1.827 s early | 2.944 s early | 2.780 s early | 2.406 s early |
| Wrestling at 42 s | Late | 2.736 s early | Late | 1.641 s early |
| Distant training at 62 s | Miss | Miss | Miss | Miss |
| Archival boxing at 82 s | Late | 2.515 s early | Late | 1.893 s early |
| Successful preview samples | 13 | 63 | 14 | 62 |
| Failed samples | 6 | 3 | 6 | 3 |

The first boxing clip had slightly less lead on TV mode in Alpha 28. Preview extraction failures remain possible. Distant or brief action may be missed. The experiment does not measure actual assaults, blood, wounds or partial nudity. No physical ARM device testing.

### Diagnostics by clip

| Release and output | Boxing | Wrestling | Training | Archival |
| --- | --- | --- | --- | --- |
| 27 Standard | [Snapshot](combat28/Before1-0.png) | [Snapshot](combat28/Before1-1.png) | [Snapshot](combat28/Before1-2.png) | [Snapshot](combat28/Before1-3.png) |
| 28 Standard | [Snapshot](combat28/AfterStd-0.png) | [Snapshot](combat28/AfterStd-1.png) | [Snapshot](combat28/AfterStd-2.png) | [Snapshot](combat28/AfterStd-3.png) |
| 27 TV | [Snapshot](combat28/BeforeTV-0.png) | [Snapshot](combat28/BeforeTV-1.png) | [Snapshot](combat28/BeforeTV-2.png) | [Snapshot](combat28/BeforeTV-3.png) |
| 28 TV | [Snapshot](combat28/AfterTV-0.png) | [Snapshot](combat28/AfterTV-1.png) | [Snapshot](combat28/AfterTV-2.png) | [Snapshot](combat28/AfterTV-3.png) |

## What changed

- Added descriptions of punches, grappling, chokeholds and sparring, with additional neutral examples. TinyCLIP selects the strongest eligible category instead of returning the first category over threshold. Explicit and graphic safety models keep their existing priority.
- Standard physical violence margin moved from 0.035 to 0.025. Sensitive stays at 0.015. Sports and play can trigger a cover. Turn Physical violence off to disable that class.
- With violence enabled and at least five seconds of measured lead, preview requests can start 400 ms apart instead of 650 ms. A single preview runs at once. Decoding, inference, playback speed and available buffer determine actual throughput.
- The remote reader retains up to three 512 KiB pages to reduce repeated downloads when alternating between the video and sample index. The 12-request budget per preview still applies. Look-ahead uses additional traffic and CPU.

## Protocol

Android 16 x86_64 emulator, signed universal release builds, TV mode and Standard, one playback per build per mode. Family defaults, no saved timestamps or metadata, synthetic Xtream HTTP range server on loopback. The same 100-second H.264 file includes five seconds of moving footage per scene between color bars. No fixture or movie is distributed with the app. SHA-256 of the test file `b857eff5eac7c0211bf9c59d8400571125e2def0c1b5a62eb4ba05d0cc79e6d0`.

The reference point is the first frame of each clip, not an individual blow. We paused around eight seconds after each onset to read Family → AI diagnostics. Counters are cumulative. We checked for a new first masked draw with mute, a rise in flagged samples and visible coverage in local screen recordings sampled at 10 fps. The diagnostics retain earlier times across missed clips. Late covers were identified from the recording. No frame-perfect guarantee.

## Footage and credits

- 22 s · [Boxing in Mitchells Plain.webm](https://commons.wikimedia.org/wiki/File:Boxing_in_Mitchells_Plain.webm) · Bernard303, CC BY-SA 4.0 · start 0 s
- 42 s · [Ijaw Wrestlers in Igbedi community, Bayelsa state.webm](https://commons.wikimedia.org/wiki/File:Ijaw_Wrestlers_in_Igbedi_community,_Bayelsa_state.webm) · Christopher Wonder Osariemen, CC BY-SA 4.0 · start 5 s
- 62 s · [Boxing training.webm](https://commons.wikimedia.org/wiki/File:Boxing_training.webm) · Evworo, CC BY-SA 3.0 · start 1 s
- 82 s · [Men Boxing.webm](https://commons.wikimedia.org/wiki/File:Men_Boxing.webm) · W.K.L. Dickson and William Heise, public domain · start 4.2 s

Local test excerpts were trimmed, scaled and muted. [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) · [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). To recreate the input, place those four source files under the names ring.webm, wrest.webm, training.webm and men.webm in that order in an empty folder with FFmpeg on PATH. Run in PowerShell.

```powershell
$d='.'
ffmpeg -loglevel error -n -f lavfi -i "smptebars=size=384x256:rate=24:duration=100" -i "$d/ring.webm" -ss 5 -i "$d/wrest.webm" -ss 1 -i "$d/training.webm" -ss 4.2 -i "$d/men.webm" -f lavfi -i "anullsrc=r=44100:cl=stereo" -filter_complex "[1:v]fps=24,scale=384:256:force_original_aspect_ratio=decrease,pad=384:256:(ow-iw)/2:(oh-ih)/2,setsar=1,trim=duration=5,setpts=PTS-STARTPTS+22/TB[p0];[0:v][p0]overlay=eof_action=pass:enable='between(t,22,26.990000000000002)'[o0];[2:v]fps=24,scale=384:256:force_original_aspect_ratio=decrease,pad=384:256:(ow-iw)/2:(oh-ih)/2,setsar=1,trim=duration=5,setpts=PTS-STARTPTS+42/TB[p1];[o0][p1]overlay=eof_action=pass:enable='between(t,42,46.99)'[o1];[3:v]fps=24,scale=384:256:force_original_aspect_ratio=decrease,pad=384:256:(ow-iw)/2:(oh-ih)/2,setsar=1,trim=duration=5,setpts=PTS-STARTPTS+62/TB[p2];[o1][p2]overlay=eof_action=pass:enable='between(t,62,66.99)'[o2];[4:v]fps=24,scale=384:256:force_original_aspect_ratio=decrease,pad=384:256:(ow-iw)/2:(oh-ih)/2,setsar=1,trim=duration=5,setpts=PTS-STARTPTS+82/TB[p3];[o2][p3]overlay=eof_action=pass:enable='between(t,82,86.99)'[o3]" -map "[o3]" -map 5:a -t 100 -c:v libx264 -preset veryfast -g 12 -crf 20 -c:a aac -movflags +faststart "$d/motion.mp4"
```
