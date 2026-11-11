# Build guide

Toolchain: AGP 9.5.0, Kotlin 2.4.21, Gradle 9.8.2, JDK 17+. The Gradle wrapper cannot download on the build server, so the server's installed `gradle` is used.

```
cd ~/FontLab
./sync.sh                         # rsync sources to himtenduh:~/RJ/FontLab (keeps keystore.properties, build dirs)
./gw.sh :app:testDebugUnitTest    # JVM tests (24)
./gw.sh :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk  (applicationId app.fontlab.debug)
./gw.sh :app:assembleDebugAndroidTest
./gw.sh :app:assembleRelease :app:bundleRelease
```
Fetch artifacts: `scp himtenduh:RJ/FontLab/app/build/outputs/apk/debug/app-debug.apk build_out/`.

Device tests (adb at `~/Android/platform-tools`):
```
adb -s <serial> install -r build_out/test.apk
adb -s <serial> shell am instrument -w -e class app.fontlab.EngineInstrumentedTest app.fontlab.debug.test/androidx.test.runner.AndroidJUnitRunner
```
Gotchas: `sync.sh` uses `--delete`; never keep files you need inside the synced tree on the server (the release keystore lives in `~/RJ/_signing/fontlab/`). Assets are stored uncompressed for `.ttf` (`noCompress`). Regenerate templates/symbols with `python3 tools/gen_assets.py`.
