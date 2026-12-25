# MyKidsJukebox

Use the existing checkout. The Android Gradle root is `App/`. Use the checked-in
Gradle 9.3.1 wrapper with JDK 21, SDK platform 36.1 and Build Tools 36.0.0.
The wrapper script is not executable, so invoke it with Bash.

In each configured Codex Cloud shell, run `source /workspace/mykids-env.sh`.
This sets up the toolchain, proxy and writable caches and changes into
`/workspace/MyKidsJukebox/App`. If missing, run the cloud installation script.
In other environments, configure the SDK and JDK and run `cd App` from the repo root.

## Checks

```bash
# Unit tests, including Robolectric
bash gradlew --max-workers=4 :app:testDebugUnitTest
# Full CI check
bash gradlew --max-workers=4 :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
# Verify the debug APK
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify app/build/outputs/apk/debug/app-debug.apk
```

Check for `BUILD SUCCESSFUL` and review `app/build/test-results/testDebugUnitTest/`.
The first run needs network access for Gradle dependencies and Robolectric.
Only run `bash gradlew :app:connectedDebugAndroidTest` with an available API 26+
device or emulator listed by `adb devices`.

APKs are under `app/build/outputs/apk/`. The release output is unsigned.
Keep signing credentials out of the checkout and Codex. See [Android CI](ANDROID-CI.md).
