# F-Cam 1.1.2

[Download the APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-1.1.2/FCam-1.1.2.apk) · [Checksum](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-1.1.2/SHA256SUMS) · [Installation](#installation) · [Recovery](#recovery)

## Camera controls

| Rear view | Front view |
| --- | --- |
| <img src="screenshots/rear-camera.png" width="236" alt="Rear camera switch, startup camera and PiP"> | <img src="screenshots/front-camera.png" width="284" alt="Front camera switch, startup camera, mirror and PiP"> |

- Tap **Rear** or **Front** to switch inputs. Only the front camera has a mirror button.
- Drag the bar toward one of the [six marked positions](screenshots/drag-1280.png). Let go when the spot you want lights up. The bar stays there the next time you open F-Cam.
- The controls fade after three seconds of live video. Tap once to bring them back, then tap the button you want.
- Tap the picture-in-picture icon to keep the live video visible over another app.

## Startup camera

If you only have a rear camera, choose **Rear camera**. To open on the front view every time, choose **Front camera**. In **Auto**, F-Cam waits up to four seconds for a rear signal before trying the front camera once. You can still switch views manually.

<img src="screenshots/startup-camera.png" width="420" alt="Which camera opens first? Auto is selected above Rear camera and Front camera.">

## Split screen

Open F-Cam beside another app and drag the divider to resize the picture. You may see black bars because F-Cam keeps the original proportions. In a narrow pane, **Startup camera** shortens to **Startup** or the name of the selected camera.

| After a touch | After three idle seconds |
| --- | --- |
| <img src="screenshots/split-640.png" width="320" alt="A 16:9 test pattern with the controls above it"> | <img src="screenshots/split-idle-640.png" width="320" alt="The same image with faded controls above it"> |

## Installation

This update is for the two-input Microntek F-Cam system app on Eonon QCM6125 units running Android 13. Check the original `HCTFrontView.apk` (`com.microntek.frontview`, version code 1) against the [factory checksum](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/factory-fcam-1.0/SHA256SUMS).

1. Park out of reverse and leave the head unit on. Check that the factory camera works, back up its APK and confirm you can restore it with **Uninstall updates**.
2. Compare the downloaded APK with the [release checksum](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-1.1.2/SHA256SUMS). The factory app and this update use a shared Android development certificate.
3. Open `FCam-1.1.2.apk` and select **Update**. Cancel if Android asks to uninstall the system app or install a second app.
4. While parked, open **F-Cam** and check that the picture is live and correctly oriented. Check that reverse still takes over and shows the original guides. Restore the factory app if the video freezes, the wrong view appears or the guides change.

## Recovery

Close F-Cam and choose **Settings → Apps → F-Cam → Uninstall updates**. This may reset your camera preferences. Check both the original F-Cam view and the reverse screen afterward.

## Updates and privacy

Open **Startup camera → Check for updates**. If a newer version is available, select **Download APK from GitHub**.

By default, the app sends general usage data and anonymous crash reports. [Reporting settings](PRIVACY.md)

<a name="source-and-reproduction"></a>

[Build F-Cam from source](../BUILDING.md#custom-f-cam)

---

[Made by HamzaETTH](https://github.com/HamzaETTH)
