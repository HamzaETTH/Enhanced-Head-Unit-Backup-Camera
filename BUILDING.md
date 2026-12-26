# Building the APK and Android library

Use JDK 17, Gradle 8.9, Android SDK Platform 34 and Build Tools 34.0.0. Set `ANDROID_HOME` to your SDK and set `JAVA_HOME` to a full JDK. The first build needs Google Maven and Maven Central.

```sh
gradle testDebugUnitTest assembleRelease
```

The build runs without a vehicle or a copy of the factory APK.

| Output | Path |
| --- | --- |
| Standalone app | `app/build/outputs/apk/release/app-release-unsigned.apk` |
| Launcher library | `build/outputs/aar/Enhanced-Head-Unit-Backup-Camera-release.aar` |

For local development use `gradle :app:assembleDebug`. The debug APK has a different signing certificate from the published app. To sign your own release, use Android Build Tools with your own keystore.

```sh
apksigner sign --ks /path/to/your.keystore --out Enhanced-Head-Unit-Backup-Camera.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify --verbose --print-certs Enhanced-Head-Unit-Backup-Camera.apk
```

The published APK’s signing certificate has SHA-256 fingerprint `cab850e8bbb2e121fbdbef99fd8d71a18ff75333906c1d06ee17bcff1626837a`. The release also includes `backup-camera-1.1.0.aar` and `SHA256SUMS`. To check both files locally, download all three into one folder and run `sha256sum -c SHA256SUMS`.

## Verification

**Standalone APK v1.1.0.** The app suite runs 13 scenarios on simulated Android 13 and 14, plus three Android 13 layout checks. It covers first-run consent, both launcher entries, missing Waze, incompatible devices, a non-system camera, active or unavailable reverse state, interruptions, sleep, lock and stale launches. It renders the setup and warning screens at 1280 × 640, 536 × 400 and 400 × 320. The test double for the Microntek framework exists only in the test source set.

The standalone APK still needs a parked test of vendor API access, real video and window placement. The on-car results below refer to the earlier launcher integration.

The six Robolectric tests cover a single successful switch, both pair positions and unsupported targets, an already-selected rear view, invalid or stale controls, the wrong window and timeout, and cancellation during a change in vehicle state. The tests use simulated controls and an API 34 runtime.

**Rear selection on launch.** During the parked Android 13 Eonon QCM6125 test, both **Backup cam** and **Waze + F-Cam** switched from front to rear once. The front-only mirror control disappeared. Closing F-Cam stopped the rear preview. Automatic reverse was outside this test.

**Split screen.** The owner confirmed Waze and the rear camera working side by side on the Eonon. An earlier launch test showed F-Cam full screen with Waze behind it. The library requests adjacent windows, and the launcher and firmware determine their placement. To verify both features on another unit, check that Waze stays visible and F-Cam selects the rear input without a second tap.

## Source map

| File | Responsibility |
| --- | --- |
| [CameraActivity.java](app/src/main/java/io/github/hamzaetth/backupcamera/app/CameraActivity.java) | Launcher icons, setup and compatibility messages |
| [CameraService.java](app/src/main/java/io/github/hamzaetth/backupcamera/app/CameraService.java) | Accessibility events, short polling window and cancellation |
| [ReverseState.java](app/src/main/java/io/github/hamzaetth/backupcamera/app/ReverseState.java) | Read-only Microntek reverse status |
| [CompanionTest.java](app/src/test/java/io/github/hamzaetth/backupcamera/app/CompanionTest.java) | Standalone app tests and layout previews |
| [CameraShortcut.java](src/CameraShortcut.java) | Launch F-Cam alone or in split screen with Waze and arm automatic rear selection |
| [ManualRear.java](src/ManualRear.java) | System app checks, short time window and one guarded switch |
| [ManualRearTest.java](tests/ManualRearTest.java) | Android unit tests |
| [AndroidManifest.xml](AndroidManifest.xml) | Package visibility for the two launch targets |

The APK supplies its own reverse-state reader. Custom launcher integrations must supply their own and stop when the signal is missing. See [integration and removal](INSTALL.md#add-the-library).
