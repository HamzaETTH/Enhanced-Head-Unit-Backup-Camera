# F-Cam 1.1.2

[Download the signed update](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-1.1.2/FCam-1.1.2.apk) · [App reporting and privacy](INSIGHTS.md)

Version 1.1.2 adds a release hint and **Diagnostics & privacy** in the startup selection menu. It passed 49 simulated tests and a signed package verification. Live validation of this release remains pending.

This patch adds a movable control bar, startup camera selection and picture-in-picture to the two-input Microntek F-Cam app. It targets the Android 13 Eonon QCM6125 firmware listed below. The [Backup Camera companion](../README.md) works with the original F-Cam 1.0. Open **F-Cam** directly when using this patch.

## Camera controls

| Rear view | Front view |
| --- | --- |
| <img src="screenshots/rear-camera.png" width="236" alt="Rear camera switch, startup camera and PiP"> | <img src="screenshots/front-camera.png" width="284" alt="Front camera switch, startup camera, mirror and PiP"> |

- **Switch cameras** by tapping the camera icon or the **Rear** or **Front** label. The label shows the current view. The mirror control appears only for the front camera.
- **Move the bar** by dragging the dotted grip or any button. Six dashed outlines appear while you drag. The mint outline shows where the bar will snap when you let go. Choose any corner, top center or bottom center. F-Cam remembers the position when you reopen it. Dragging cancels the button tap.
- **Restore the buttons** by touching the screen. In full screen and split screen, the control bar fades to 10% opacity after three seconds of live video without a touch. The first touch reveals them. Tap again to use a button. Video, PiP and warnings stay at full opacity. The controls stay visible while you drag, use the settings or have touch exploration enabled.
- **Float the camera** by tapping the picture-in-picture button when video is live on a supported head unit. Android controls where the floating window goes. The six positions apply only to the control bar.
- **Use split screen** with any second app your head unit supports. Open both apps from the system split-screen controls.

## Split screen

Drag the divider to resize F-Cam. The whole image stays centered and keeps its proportions. Black bars fill any space above and below the picture or on either side. In this 640 × 720 test window, the 16:9 image takes up 640 × 360 pixels.

| After a touch | After three idle seconds |
| --- | --- |
| <img src="screenshots/split-640.png" width="320" alt="A 16:9 test pattern with the controls above it"> | <img src="screenshots/split-idle-640.png" width="320" alt="The same image with faded controls above it"> |

The bar stays at the edge of the window in your chosen position. It is now 48 dp tall, with at least 48 × 48 dp per button. In narrow windows, **Startup camera** shortens to **Startup** or just the current choice. Tap it to change the setting.

## Drag guides

![Six dashed positions during a drag with bottom center highlighted](screenshots/drag-1280.png)

The gray fill is about 5% opaque and the highlighted mint fill is about 8% opaque. The dashed edges keep their original contrast. The outlines shrink to fit narrow windows and disappear when you release the bar, cancel, enter PiP or see a factory warning. [Compact view](screenshots/drag-400.png)

## Startup camera

Tap **Startup camera** to choose the view for the next launch. **Auto** starts with the rear camera. If there’s no signal, it switches to the front camera. **Rear camera** and **Front camera** always start on the input you choose. You can switch manually at any time.

<img src="screenshots/startup-camera.png" width="420" alt="Which camera opens first? Auto is selected above Rear camera and Front camera.">

These screenshots come from Android 13 UI tests with the original factory icons. No camera footage is included. [Compact settings](screenshots/settings-compact.png)

Auto waits about 3.2 seconds for a steady stream and gives a late signal up to 0.8 seconds more. It tries the front input once. Once video starts or you switch manually, F-Cam stays on that input. If the feed stops, **No video** covers the picture until frames return.

## Check for updates

Tap **Startup camera**, then **Check for updates** below the version and **Made by HamzaETTH** credit. If a newer patch is available, tap **Download APK from GitHub** to open its link in your browser. You choose whether to download and install it. Check the head unit and firmware requirements first.

F-Cam checks GitHub for a release hint when the app is open and when you tap the check button. It reads public release information over HTTPS. It sends no camera frames, vehicle information or device identifiers. There is no background update service or automatic installation. If the check fails, tap again to retry.

[Example with a simulated newer build](screenshots/update-example.png)

The checker reads up to 100 recent [GitHub releases](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases). It compares the installed version against uploaded assets named `FCam-<version>.apk`, for example `FCam-1.1-preview9.apk` or `FCam-1.2.0.apk`. Preview builds can see newer previews and stable builds. Stable builds skip previews and prereleases. The checker ignores the companion, factory backup and unrelated assets. A public source update alone does not trigger a download offer.

## Test status

**Preview 8** passed 49 local Android and camera selection tests. They covered 16:9 and 4:3 frames, divider changes, all six positions, reopening, resizing, drag cancellation, the front mirror control, tap-to-switch, the startup picker, fade timing, PiP and signal loss. Lint found no issues. The release checker ran locally against the live GitHub API. The four published releases contained no newer patched F-Cam APK. Simulated releases covered a newer download, retry after an error and closing settings during a check. Preview 8 has not been installed or tested on the head unit. Preview 7 was the last verified installation.

**In-car tests on December 26, 2026** confirmed Auto started on the rear feed in previews 2 and 3. Preview 2 kept presenting video in PiP over the dashboard. Preview 3 restored its full-screen controls on touch and faded them again after three seconds. Preview 1 could not load the video library as a system app update. Removing that update restored the factory app. See the [test results by build](../BUILDING.md#verification).

## Why patch F-Cam

A prior on-car test saw zero Android camera IDs and an independently installed test app could not load the head unit’s private CVBS library. F-Cam owns the actual video surface. It accepts surface-size changes, receives frame and interruption callbacks, and stops the native preview in onStop. The original manual camera uses its own package, separate from the automatic reverse screen. This patch leaves BackView, the vehicle manager and parking-line calibration untouched.

The factory signal flag starts true before any video arrives. The code uses callback times and frame dimensions, plus explicit rear signal-loss events. It does not read pixels, save images or record video. Repeated blank frames may still look like a live feed. The behavior with an unplugged input remains unverified. See [Android PiP](https://developer.android.com/develop/ui/views/picture-in-picture) and [native library access](https://source.android.com/docs/core/permissions/namespaces_libraries).

## Offline evidence

The signed update has the original package `com.microntek.frontview`, version code 12 and version name `1.1.2`. All APK resources match the source byte for byte. The package, SDK levels and camera activity identity are unchanged. The app uses the network for diagnostics and release checks. Fine and coarse location permissions support the optional one-time GPS request. The manifest adds resizing, PiP and size-change handling, and allows F-Cam in Recents. The app requests no overlay or recording permission. The local APK includes the camera library and its required runtime libraries. A local stub declines hardware module loading. The build leaves the system libraries untouched.

## Parked test and recovery

1. Use the vehicle head unit only, parked and powered, with the factory view inactive. Before installation verify the current package, original APK digest, version, certificate, system-app status, factory path, PiP feature and working factory F-Cam. Check that the device offers a specific **Uninstall updates** path for this system app. Keep the backup, original settings and recovery access available. Stop if anything differs or recovery cannot be confirmed.
2. Confirm the preview checksum against the supplied SHA256SUMS. The reference unit uses a shared Android development certificate. A matching certificate alone does not establish provenance. Apply only an ordinary in-place update after authorization. Do not uninstall, disable or overwrite the system copy.
3. Launch F-Cam manually. Check real rear video, orientation, the availability of the front switch, the Auto timing and the mirror control. Check Auto, Rear and Front across close and reopen. With a single rear camera, verify that an unused front input does not cause a loop. Restore Auto or choose Rear.
4. Check full screen and split screen with an app of choice. Move the divider and check that the same scene stays visible edge to edge, with no change in the shape of objects. Try the camera switch, startup picker and all six bar positions at each size. Check that idle controls fade in both modes, the first tap restores them and the second performs the selected action. Check for updates and confirm no browser opens without a download tap. Enter, move, expand and close PiP. Check for cropping, black frames, frozen images, incorrect input labels and continued preview after close. Inspect the FCamPreview and HCT-CVBS log tags for transitions. No video capture is needed.
5. Confirm factory camera priority separately in a controlled parked check. Stop at any interference with the factory view, loss of signal, or missing or changed parking guides. Do not simulate vehicle signals or change calibration.
6. If needed, close F-Cam and use **Uninstall updates** for F-Cam only. This may reset F-Cam preferences. On this Android 13 unit the tested shell command is `pm uninstall-system-updates com.microntek.frontview` on the verified head unit. Always include the package name. Verify the original system path, version code 1, original digest, camera operation and normal factory reverse view before relying on it. If that control is unavailable, stop and reassess with the hardware. A lower version APK may be refused as a downgrade.

**FCam-1.1.2.apk SHA-256**

`6ffbc98282b8191d2f3fb9dde91de79779c0916b6361c1ee3e16e0aca47a93bf`

## Source and reproduction

The source build has no reporting token. See [release configuration](INSIGHTS.md) before signing. To reuse the verified ARM64 libraries from a previous custom build, replace the native and Zig arguments with `--runtime-apk PATH_TO_CUSTOM_FCAM`. The build checks each library digest.

Supply Zig 0.13.0 and the five exact ARM64 files named in native.py from the reference unit’s /system/lib64 directory. Supply the exact factory APK, Apktool 2.6.1, JDK 17, Android SDK 34 with Build Tools 34.0.0, Python 3 and Gradle 8.9. The build checks the input digests before decoding. Run from this folder with fresh output paths. Signing is separate and requires an authorized compatible identity. For Android screenshots with the original icons, pass the path to the reference APK as shown below. The generated PNGs appear in `build/previews/`.

```sh
gradle testDebugUnitTest lintDebug -PfactoryApk=HCTFrontView.apk
python -IB build.py --apk HCTFrontView.apk --apktool apktool_2.6.1.jar --jdk JDK_PATH --sdk ANDROID_SDK_PATH --native NATIVE_DIRECTORY --zig ZIG_EXECUTABLE --out build/preview
python -IB verify.py --apk HCTFrontView.apk --apktool apktool_2.6.1.jar --jdk JDK_PATH --sdk ANDROID_SDK_PATH --preview FCam-1.1-preview8.apk
```

- Factory APK SHA-256 `5d6f72d1e079451a391fc39ea3b987ab587c6b4ef733ad2c77dd4f8034b390fe`
- Factory and preview certificate SHA-256 `a40da80a59d170caa950cf15c18c454d47a39b26989d8b640ecd745ba71bf5dc`
- Apktool SHA-256 `bc2b9a87ac5a86905b6ca343c21a0db3bc37bdd51154bc9cdf65523d95895d34`

`hooks.py` connects the original lifecycle, signal, input and frame callbacks to `CameraBase.java`. `FeedPolicy.java` holds startup and loss decisions. `VideoFit.java` sizes the video surface using the incoming frame dimensions. It assumes 16:9 until the first frame arrives and for single-field CVBS buffers (960 or 1920 pixels wide by 240 or 288 lines). `FcamUpdates.java` checks the public releases. `CameraBar.java` renders the controls and `DockBar.java` handles dragging and saves the position. `manifest.py` makes the narrow binary manifest change to avoid changing SDK levels when recompiling resources. The signed preview APK, firmware libraries and signing material are excluded from this source tree.
