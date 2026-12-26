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

The published APK’s signing certificate has SHA-256 fingerprint `cab850e8bbb2e121fbdbef99fd8d71a18ff75333906c1d06ee17bcff1626837a`. The release also includes `backup-camera-1.1.1.aar` and `SHA256SUMS`. To check both files locally, download all three into one folder and run `sha256sum -c SHA256SUMS`.

## Verification

### Patched F-Cam previews on the Eonon

On December 26, 2026, the Eonon QCM6125 running Android 13 had two camera inputs and one rear camera connected. The tests used the F-Cam icon while reverse was inactive. These previews update `com.microntek.frontview` directly. The build commands above produce the separate Backup Camera companion and launcher library.

| Build | Hardware result |
| --- | --- |
| 1.1 preview 1 | Android blocked access to the factory video library. Removing the update restored F-Cam 1.0. The factory APK matched the original checksum and its preview started and stopped normally. |
| 1.1 preview 2 | With the camera runtime bundled in the APK, Auto opened the rear input. Android reported a pinned PiP window over the dashboard and the camera surface continued presenting frames. |
| 1.1 preview 3 | Auto opened the rear input again. A touch redrew the full-screen controls, followed by the fade about three seconds later. New frames continued arriving on the rear input throughout. |

Preview 3 passed 31 automated checks. They covered the 10% idle opacity, touch recovery and full opacity in PiP and split screen. The in-car test did not cover automatic reverse priority, front-camera fallback, signal loss or split screen with the patched builds.

### F-Cam preview 4 on simulated Android 13

The [preview project](factory/README.md#source-and-reproduction) passed 34 checks and lint. Tests dragged the control bar to all six positions, reopened the app, resized the pane and verified that dragging did not activate any buttons. They also checked the combined camera switch, front-only mirror control and startup picker. The README screenshots use the factory icons rendered in the test activity. The in-car check for preview 4 covered installation over preview 3 and verification of the installed APK checksum. The gesture tests ran in simulation.

### Public Backup Camera app and launcher library

**Standalone APK v1.1.1.** The app suite runs 14 scenarios on simulated Android 13 and 14, plus three Android 13 layout checks. It covers first-run consent, a single launcher entry, same-pane and adjacent launches, incompatible devices, a non-system camera, active or unavailable reverse state, interruptions, sleep, lock and stale launches. It renders the setup and warning screens at 1280 × 640, 536 × 400 and 400 × 320. The test double for the Microntek framework exists only in the test source set.

The standalone APK still needs an in-car test of vendor API access, real video and window placement.

**Launcher library.** The six Robolectric tests cover a single successful switch, both pair positions and unsupported targets, an already-selected rear view, invalid or stale controls, the wrong window and timeout, and cancellation during a change in vehicle state. The tests use simulated controls and an API 34 runtime.

### Earlier launcher integration on the Eonon

**Rear selection on launch.** During the parked Android 13 Eonon QCM6125 test, the shortcut switched from front to rear once both on its own and as part of a split-screen launch. The front-only mirror control disappeared. Closing F-Cam stopped the rear preview. Automatic reverse was outside this test.

**Split screen.** The owner confirmed side-by-side camera use on the Eonon. An earlier launch test showed F-Cam full screen. The standalone app declares a resizable activity and launches only F-Cam. On the target unit, choose a second app using the system controls and check that both remain visible after the camera opens.

## Source map

| File | Responsibility |
| --- | --- |
| [CameraActivity.java](app/src/main/java/io/github/hamzaetth/backupcamera/app/CameraActivity.java) | Launcher entry, setup and compatibility messages |
| [CameraService.java](app/src/main/java/io/github/hamzaetth/backupcamera/app/CameraService.java) | Accessibility events, short polling window and cancellation |
| [ReverseState.java](app/src/main/java/io/github/hamzaetth/backupcamera/app/ReverseState.java) | Read-only Microntek reverse status |
| [CompanionTest.java](app/src/test/java/io/github/hamzaetth/backupcamera/app/CompanionTest.java) | Standalone app tests and layout previews |
| [CameraShortcut.java](src/CameraShortcut.java) | Launch only F-Cam and arm automatic rear selection |
| [ManualRear.java](src/ManualRear.java) | System app checks, short time window and one guarded switch |
| [ManualRearTest.java](tests/ManualRearTest.java) | Android unit tests |
| [AndroidManifest.xml](AndroidManifest.xml) | Package visibility for the factory F-Cam app |

The APK supplies its own reverse-state reader. Custom launcher integrations must supply their own and stop when the signal is missing. See [integration and removal](INSTALL.md#add-the-library).
