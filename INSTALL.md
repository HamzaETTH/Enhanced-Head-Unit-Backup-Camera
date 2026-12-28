# Install Backup Camera

Download the [signed APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/v1.1.1/Enhanced-Head-Unit-Backup-Camera.apk) for your Android 13 or newer head unit. The APK adds one **Backup Camera** icon to your existing launcher.

## Check your unit

Keep the vehicle parked and powered. Open the original F-Cam manually. Compare the left camera switch and the right mirror button on both inputs. The mirror button should disappear on rear. If your UI behaves differently, leave switching manual. A matching model name alone cannot identify the installed app.

The [original F-Cam 1.0 APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/factory-fcam-1.0/HCTFrontView.apk) is available for comparison. Backup Camera requires F-Cam to be a system app at `/system/app/HCTFrontView/HCTFrontView.apk`. Sideloading the factory APK alone won’t meet that requirement. The shortcut also checks the model, package, activity, version code and visible controls.

To compare your copy, check its SHA-256 against `5d6f72d1e079451a391fc39ea3b987ab587c6b4ef733ad2c77dd4f8034b390fe` or use the [factory checksum file](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/factory-fcam-1.0/SHA256SUMS).

## Set up the APK

1. Keep the original F-Cam and BackView apps installed. Open `Enhanced-Head-Unit-Backup-Camera.apk` on the head unit and follow the installer. The package name is `io.github.hamzaetth.backupcamera.app`.
2. While parked and out of reverse, open **Backup Camera**. Read the access explanation and tap **Open Accessibility**.
3. In Android accessibility settings, enable **Backup Camera**. Return to the app and tap **Open backup camera**. Verify the view, then tap the manual switch and check that your choice sticks.
4. For split screen, use the head unit’s split-screen controls to choose another app and select **Backup Camera** for the second pane. Check that both windows remain visible. The factory F-Cam app may open full screen on some firmware.

Accessibility gives a service the ability to read screen content and interact with controls. This service subscribes to F-Cam events. For up to 3.5 seconds after launch it checks the foreground window, looks for the two F-Cam controls and can tap the input switch once. It requests no camera, storage or internet permission. The factory app displays the video.

### Troubleshooting

- **Accessibility is restricted.** Review [Android’s guidance on restricted settings](https://support.google.com/android/answer/12623953?hl=en). Only grant access if you trust the APK and understand what the service can do.
- **F-Cam unavailable.** Check the hardware and factory build against the [compatibility table](README.md#compatibility). Leave switching manual on unsupported units.
- **Reverse status unavailable.** Let the head unit finish starting and try again while parked. Automatic launch requires an explicit inactive reading from the Microntek `backview` signal.
- **Front view stays on.** Use the original switch. Confirm that the service is enabled and the mirror control behaves as described above. The shortcut never retries a completed switch.
- **Removal.** Disable **Backup Camera** under Accessibility and uninstall **Backup Camera**. The factory apps stay installed.

## Add the library

This section is only for developers building the shortcut into a launcher. The standalone APK already contains the library. Use a single integration for each launch.

Verify the downloaded files with `sha256sum -c SHA256SUMS`. Copy the AAR to your app module's `libs/` directory and add the following Gradle dependency.

```groovy
dependencies {
    implementation files('libs/backup-camera-1.1.1.aar')
}
```

Use API 33 or later. The library declares package visibility only for F-Cam. It does not register an activity or a service. Your foreground activity and user-enabled accessibility service must run in the same process on the main thread.

## Connect your launcher

Use **Backup Camera** to launch F-Cam and automatically select the rear input. Your launcher controls the window layout.

Use a live vehicle state reader. Its `clear` callback must return true **only** when the reverse camera is known to be inactive. On the tested head unit the host reads the Microntek `backview` state. Return false on missing data, startup, read errors and active reverse. Leave the automatic shortcut disabled if this signal is unavailable.

```java
import io.github.hamzaetth.backupcamera.CameraShortcut;
import io.github.hamzaetth.backupcamera.ManualRear;
import java.util.function.BooleanSupplier;

// In the activity. vehicle is your host's state reader.
BooleanSupplier clear = vehicle::reverseKnownInactive;
backup.setOnClickListener(v -> CameraShortcut.open(this, clear));
```

The default call starts only F-Cam. In multi-window mode it requests the current pane. The optional `CameraShortcut.open(this, true, clear)` overload asks Android to open F-Cam adjacent to the calling activity. Neither call selects or starts a companion app. See [Android’s multi-window guide](https://developer.android.com/develop/ui/views/layout/support-multi-window-mode) for launch behavior.

The return value tells you whether the launch request succeeded. If your launcher starts F-Cam directly as part of a split layout, call `ManualRear.launched(context, clear, cameraIntent)` immediately afterward. Complete the accessibility integration below for automatic switching.

## Observe the active window

Explain the accessibility use to the owner before they enable it. The host service needs window content access and view IDs. Limit reporting to the camera package if the service exists solely for this feature.

```xml
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:packageNames="com.microntek.frontview"
    android:accessibilityEventTypes="typeWindowStateChanged|typeWindowsChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagReportViewIds"
    android:canRetrieveWindowContent="true" />
```

Run the following inside the service during window changes and from the host's 250 ms visibility check. Use the same live state source as the launcher. Call `ManualRear.cancel()` immediately on sleep, lock, reverse activation, unknown state, interruption or teardown.

```java
if (ManualRear.pending()) {
    ManualRear.check(this, vehicle::reverseKnownInactive);
}
```

The lookup uses resource IDs, never fixed coordinates. If the correct controls appear, it consumes the request before sending one click. Use the manual switch if the selection does not change.

## Remove a launcher integration

Remove the button callbacks and service integration, then remove the library dependency. If you added a dedicated accessibility service, disable it in Android settings. The original F-Cam and BackView packages remain installed throughout.
