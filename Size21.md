# Alpha 21 • Smaller standalone installers

Install one file over the existing app. All four use the same package ID and test signing certificate as Alpha 20. Keep the universal installer if unsure about the CPU. Android can run a 32-bit OS on a 64-bit chip. The dual ARM build covers both ARM operating systems. Use the device ABI list (adb shell getprop ro.product.cpu.abilist) for the single-architecture installers.

| Installer | Device | Bytes | Reduction from Alpha 20 |
|---|---|---:|---:|
| LumaFold-ARM.apk | ARM 32 or 64 bit | 98,962,983 | 53.9% |
| LumaFold-arm64.apk | arm64-v8a | 83,237,229 | 61.3% |
| LumaFold-arm32.apk | armeabi-v7a | 77,057,241 | 64.1% |
| LumaFold.apk | Universal including x86 and x86_64 | 151,927,323 | 29.3% |

Alpha 20 was 214,881,971 bytes. Sizes describe APK files. Installed storage also depends on Android, playlists and caches. Release builds use existing R8 and resource shrinking. Dedicated APKs omit unrelated native code. Models stay local and uncompressed for mapping. No new downloads, lower sampling rates or image-quality changes.

## Build and checks

Use the SDK and JDK in STATUS.md. From the repository root, build one set at a time and copy the output before the next build. The release task uses the configured release key or the local debug key for test distribution. A different key cannot update an existing install.

```powershell
./gradlew.bat :app:assembleRelease :app:testDebugUnitTest -PperAbi=true "-Dorg.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8" --max-workers=5
Copy-Item app/build/outputs/apk/release/app-universal-release.apk LumaFold.apk
Copy-Item app/build/outputs/apk/release/app-arm64-v8a-release.apk LumaFold-arm64.apk
Copy-Item app/build/outputs/apk/release/app-armeabi-v7a-release.apk LumaFold-arm32.apk
./gradlew.bat :app:assembleRelease -ParmOnly=true "-Dorg.gradle.jvmargs=-Xmx4096m -Dfile.encoding=UTF-8" --max-workers=5
Copy-Item app/build/outputs/apk/release/app-release.apk LumaFold-ARM.apk
python verify_apks.py alpha20.apk LumaFold.apk=all "LumaFold-ARM.apk=armeabi-v7a,arm64-v8a" LumaFold-arm64.apk=arm64-v8a LumaFold-arm32.apk=armeabi-v7a
```

Archive checks compared SHA-256 for every packaged app asset and matching native library with Alpha 20, excluding generated dex optimization profiles. All four passed. Android apksigner verified each signature and a matching certificate. Release lint and builds passed. 127 debug unit tests passed, one skipped.

On an x86_64 Android emulator, the [universal build](docs/screenshots/Universal21.png) installed over [Alpha 20](docs/screenshots/Before21.png), preserved the library and resumed a synthetic VOD. [Family diagnostics](docs/screenshots/Scan21.png) showed six results per model, including four ahead samples, zero capture failures. The [x86_64 standalone](docs/screenshots/Split21.png) also installed and [refreshed the synthetic Xtream library](docs/screenshots/Import21.png). ARM payloads were checked statically. Physical ARM playback remains unverified.

Three force-stop launches of Entry with adb am start -W, three seconds apart, returned 715, 739, 807 ms for Alpha 20 and 185, 277, 191 ms for the optimized universal build. The old build was sampled during host compilation, so these are smoke measurements only. They do not establish a speedup or guarantee TV performance. Next check sustained playback, thermal behavior and remote navigation on a low-memory ARM TV.
