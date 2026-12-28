# Building the camera apps

## Custom F-Cam

Run the following commands from `factory/`. See [release configuration](factory/INSIGHTS.md) before signing. To reuse the verified ARM64 libraries from a previous custom build, replace the native and Zig arguments with `--runtime-apk PATH_TO_CUSTOM_FCAM`. The build checks each library digest.

Supply Zig 0.13.0 and the five exact ARM64 files named in native.py from the reference unit’s /system/lib64 directory. Supply the exact factory APK, Apktool 2.6.1, JDK 17, Android SDK 34 with Build Tools 34.0.0, Python 3 and Gradle 8.9. The build checks the input digests before decoding. Use fresh output paths. Signing is separate and requires an authorized compatible identity. For Android screenshots with the original icons, pass the path to the reference APK as shown below. The generated PNGs appear in `build/previews/`.

```sh
gradle testDebugUnitTest lintDebug -PfactoryApk=HCTFrontView.apk
python -IB build.py --apk HCTFrontView.apk --apktool apktool_2.6.1.jar --jdk JDK_PATH --sdk ANDROID_SDK_PATH --native NATIVE_DIRECTORY --zig ZIG_EXECUTABLE --out build/preview
python -IB verify.py --apk HCTFrontView.apk --apktool apktool_2.6.1.jar --jdk JDK_PATH --sdk ANDROID_SDK_PATH --preview FCam-1.1.2.apk
```

- Factory APK SHA-256 `5d6f72d1e079451a391fc39ea3b987ab587c6b4ef733ad2c77dd4f8034b390fe`
- Factory and update certificate SHA-256 `a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc`
- Apktool SHA-256 `bc2b9a87ac5a86905b6ca343c21a0db3bc37bdd51154bc9cdf65523d95895d34`

`hooks.py` connects the original lifecycle, signal, input and frame callbacks to `CameraBase.java`. `FeedPolicy.java` holds startup and loss decisions. `VideoFit.java` sizes the video surface using the incoming frame dimensions. It assumes 16:9 until the first frame arrives and for single-field CVBS buffers (960 or 1920 pixels wide by 240 or 288 lines). `FcamUpdates.java` checks the public releases. `CameraBar.java` renders the controls and `DockBar.java` handles dragging and saves the position. `manifest.py` makes the narrow binary manifest change to avoid changing SDK levels when recompiling resources. The signed APK, firmware libraries and signing material are excluded from this source tree.

## Legacy Backup Camera shortcut

Use JDK 17, Gradle 8.9, Android SDK Platform 34 and Build Tools 34.0.0. Set `ANDROID_HOME` to your SDK and set `JAVA_HOME` to a full JDK. The first build needs Google Maven and Maven Central.

```sh
gradle testDebugUnitTest :app:assembleRelease
```

The unsigned APK is at `app/build/outputs/apk/release/app-release-unsigned.apk`.

For local development use `gradle :app:assembleDebug`. The debug APK has a different signing certificate from the published app. To sign your own release, use Android Build Tools with your own keystore.

```sh
apksigner sign --ks /path/to/your.keystore --out Enhanced-Head-Unit-Backup-Camera.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify --verbose --print-certs Enhanced-Head-Unit-Backup-Camera.apk
```

The published APK’s signing certificate has SHA-256 fingerprint `cab850e8bbb2e121fbdbef99fd8d71a18ff75333906c1d06ee17bcff1626837a`.

## Shortcut source map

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

## Verification

### Patched F-Cam previews on the Eonon

On December 26, 2026, the Eonon QCM6125 running Android 13 had two camera inputs and one rear camera connected. The tests used the F-Cam icon while reverse was inactive. These previews update `com.microntek.frontview` directly. The legacy shortcut uses a separate package.

| Build | Hardware result |
| --- | --- |
| 1.1 preview 1 | Android blocked access to the factory video library. Removing the update restored F-Cam 1.0. The factory APK matched the original checksum and its preview started and stopped normally. |
| 1.1 preview 2 | With the camera runtime bundled in the APK, Auto opened the rear input. Android reported a pinned PiP window over the dashboard and the camera surface continued presenting frames. |
| 1.1 preview 3 | Auto opened the rear input again. A touch redrew the full-screen controls, followed by the fade about three seconds later. New frames continued arriving on the rear input throughout. |

Preview 3 passed 31 automated checks. They covered the 10% idle opacity, touch recovery and full opacity in PiP and split screen. The in-car test did not cover automatic reverse priority, front-camera fallback, signal loss or split screen with the patched builds.

### F-Cam preview 4 on simulated Android 13

The [preview project](factory/README.md#source-and-reproduction) passed 34 checks and lint. Tests dragged the control bar to all six positions, reopened the app, resized the pane and verified that dragging did not activate any buttons. They also checked the combined camera switch, front-only mirror control and startup picker. The in-car check for preview 4 covered installation over preview 3 and verification of the installed APK checksum. The gesture tests ran in simulation.

### Legacy Backup Camera shortcut

**Standalone APK v1.1.1.** The app suite runs 14 scenarios on simulated Android 13 and 14, plus three Android 13 layout checks. It covers first-run consent, a single launcher entry, same-pane and adjacent launches, incompatible devices, a non-system camera, active or unavailable reverse state, interruptions, sleep, lock and stale launches. It renders the setup and warning screens at 1280 × 640, 536 × 400 and 400 × 320. The test double for the Microntek framework exists only in the test source set.

The standalone APK still needs an in-car test of vendor API access, real video and window placement.

**Rear camera selection.** The six Robolectric tests cover a single successful switch, both pair positions and unsupported targets, an already-selected rear view, invalid or stale controls, the wrong window and timeout, and cancellation during a change in vehicle state. The tests use simulated controls and an API 34 runtime.

### Earlier launcher integration on the Eonon

**Rear selection on launch.** During the parked Android 13 Eonon QCM6125 test, the shortcut switched from front to rear once both on its own and as part of a split-screen launch. The front-only mirror control disappeared. Closing F-Cam stopped the rear preview. Automatic reverse was outside this test.

**Split screen.** The owner confirmed side-by-side camera use on the Eonon. An earlier launch test showed F-Cam full screen. The standalone app declares a resizable activity and launches only F-Cam. On the target unit, choose a second app using the system controls and check that both remain visible after the camera opens.
