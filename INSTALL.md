# Integrating the rear camera shortcut

## Check your unit

Keep the vehicle parked and powered. Open the original F-Cam manually. Compare the left camera switch and the right mirror button on both inputs. The mirror button should disappear on rear. If your UI behaves differently, leave switching manual. A matching model name alone cannot identify the installed app.

The reference factory APK has SHA-256 `5d6f72d1e079451a391fc39ea3b987ab587c6b4ef733ad2c77dd4f8034b390fe`. The library checks the model, system app flag, package, activity, version code, APK path and visible controls. Compare the fingerprint separately when evaluating another firmware build.

## Add the library

Verify the downloaded files with `sha256sum -c SHA256SUMS`. Copy the AAR to your app module's `libs/` directory and add the following Gradle dependency.

```groovy
dependencies {
    implementation files('libs/backup-camera-1.0.0.aar')
}
```

Use API 33 or later. The library declares package visibility for F-Cam and Waze. It does not register an activity or a service. Your foreground activity and user-enabled accessibility service must run in the same process on the main thread.

## Connect your launcher

Use a live vehicle state reader. Its `clear` callback must return true **only** when the reverse camera is known to be inactive. On the tested head unit the host reads the Microntek `backview` state. Return false on missing data, startup, read errors and active reverse. Leave the automatic shortcut disabled if this signal is unavailable.

```java
import io.github.hamzaetth.backupcamera.CameraShortcut;
import io.github.hamzaetth.backupcamera.ManualRear;
import java.util.function.BooleanSupplier;

// In the activity. vehicle is your host's state reader.
BooleanSupplier clear = vehicle::reverseKnownInactive;
backup.setOnClickListener(v -> CameraShortcut.open(this, false, clear));
pair.setOnClickListener(v -> CameraShortcut.open(this, true, clear));
```

A false result means the shortcut could not start. A true result reports a launch request only. The existing camera still owns video and screen size. For a custom pair, call `ManualRear.launched(context, clear, left, right)` immediately after a successful user-requested launch.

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

## Removal

Remove the button callbacks and service integration, then remove the library dependency. If you added a dedicated accessibility service, disable it in Android settings. The original F-Cam and BackView packages remain installed throughout.
