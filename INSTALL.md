# Install the legacy Backup Camera shortcut

For custom F-Cam, use the [camera installation guide](factory/README.md#installation).

Download the [signed APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/v1.1.1/Enhanced-Head-Unit-Backup-Camera.apk) for your Android 13 or newer head unit. The APK adds one **Backup Camera** icon to your existing launcher.

## Check your unit

Keep the vehicle parked and powered. Open the original F-Cam manually. Compare the left camera switch and the right mirror button on both inputs. The mirror button should disappear on rear. If your UI behaves differently, leave switching manual.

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
- **F-Cam unavailable.** Check the hardware and factory build against the [camera requirements](README.md#compatibility). Leave switching manual on unsupported units.
- **Reverse status unavailable.** Let the head unit finish starting and try again while parked. Automatic launch requires an explicit inactive reading from the Microntek `backview` signal.
- **Front view stays on.** Use the original switch. Confirm that the service is enabled and the mirror control behaves as described above. The shortcut never retries a completed switch.
- **Removal.** Disable **Backup Camera** under Accessibility and uninstall **Backup Camera**. The factory apps stay installed.
