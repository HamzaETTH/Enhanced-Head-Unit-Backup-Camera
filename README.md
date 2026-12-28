<p align="center">
  <img src="assets/camera.svg" alt="" width="80">
</p>
<h1 align="center">Enhanced Head Unit Backup Camera</h1>
<p align="center"><strong>Choose your startup camera, move the controls and float live video over another app.</strong></p>

**[Download custom F-Cam 1.1.2](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-1.1.2/FCam-1.1.2.apk)** · [Release notes and checksum](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/tag/fcam-1.1.2) · [Compatibility and installation](factory/README.md)

This update targets the existing Microntek F-Cam system app on the verified Android 13 Eonon QCM6125 firmware. Check the original package, certificate and recovery option before installation. Use **F-Cam** directly. No shortcut app is required.

**App reporting.** Usage, device specifications, app versions and anonymous crashes are reported by default. Open the startup camera settings → **Diagnostics & privacy** to turn off crash reports. GPS and IP sharing are separate first-use choices and start off. No camera feed or images are sent. [Details](factory/INSIGHTS.md)

| Download | When to use it |
| --- | --- |
| [Custom F-Cam 1.1.2](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/fcam-1.1.2/FCam-1.1.2.apk) | Updates the compatible factory app with movable controls, startup selection, split screen and picture-in-picture. |
| [Original factory F-Cam 1.0](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/tag/factory-fcam-1.0) | Unmodified recovery archive. For a system app, use **Uninstall updates** to return to the factory version. Keep your own backup. |
| [Legacy shortcut 1.1.1](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/v1.1.1/Enhanced-Head-Unit-Backup-Camera.apk) | Opens stock F-Cam and selects rear through accessibility. See [shortcut setup](INSTALL.md). |

## Tested in the car

I tested patched versions of F-Cam in my car on December 26, 2026. My **Eonon QCM6125 running Android 13** has only a rear camera connected. In Auto mode, previews 2 and 3 both opened directly on the live rear feed.

| Build | What worked on the head unit |
| --- | --- |
| F-Cam 1.1 preview 2 | Picture-in-picture kept the rear video playing in a floating window over the dashboard. |
| F-Cam 1.1 preview 3 | The full-screen buttons faded after three idle seconds. A tap brought them back without switching cameras or interrupting the video. |

Custom F-Cam 1.1.2 passed 49 simulated tests and a signed package check. This release still needs its own in-car check. [See the test results by build](BUILDING.md#verification).

## Custom F-Cam

[Custom F-Cam 1.1.2](factory/README.md) puts the camera switch, startup setting and picture-in-picture button on one movable bar. Tap **Rear** or **Front** to switch cameras. Drag the bar to any corner or to the center of the top or bottom edge. It snaps into place and remembers your choice.

<p>
  <img src="factory/screenshots/rear-camera.png" width="252" alt="Rear camera control bar with drag handle, startup setting and picture-in-picture">
  <img src="factory/screenshots/front-camera.png" width="300" alt="Front camera control bar with the extra mirror button">
</p>

Tap **Startup camera** to choose which camera opens first. This selection takes effect the next time you open F-Cam.

<img src="factory/screenshots/startup-camera.png" width="420" alt="Startup camera settings with Auto selected, followed by Rear camera and Front camera">

These screenshots come from the Android 13 tests for preview 4. The [patch source](factory/) is available separately. These controls are available in the custom F-Cam download.

## Legacy shortcut

The following sections cover version 1.1.1 of the separate Backup Camera shortcut. For the custom camera, see the [F-Cam guide](factory/README.md).

## Split screen

Choose the other app in your head unit’s split-screen controls, then select **Backup Camera** for the camera pane. The same icon works full screen. It opens only F-Cam.

I got split screen working on my Eonon with the original launcher integration. The factory F-Cam app and firmware determine whether the video stays in the selected pane or opens full screen.

## How it works

| Action | Result |
| --- | --- |
| Tap **Backup Camera** | Opens F-Cam and selects the rear input once if the front controls are visible. |
| Tap the camera switch yourself | Your selection stays in effect. The shortcut has finished. |
| Open the original **F-Cam** icon | The manufacturer's normal startup behavior applies. |

On the tested build, the **mirror button** is visible on the front input and disappears on the rear input. The shortcut looks for both that button and the camera switch in the active F-Cam window. If either is missing, it leaves the view alone. A request expires after 3.5 seconds. The library never reads or records video.

## Compatibility

| Reference unit | Details |
| --- | --- |
| Hardware | Eonon · Qualcomm QCM6125 |
| Display | 1280 × 720 |
| Android | 13 · API 33 |
| Factory app | `com.microntek.frontview` · `HCTFrontView.apk` · version code 1 |
| Camera layout | Two inputs with a left camera switch and front-only mirror control |

The shortcut uses the stock F-Cam app. It requires Android 13 or newer, the supported QCM6125 configuration and a working Microntek reverse-state reader. The app leaves the factory reverse screen and parking lines alone.

## Legacy shortcut installation

1. While parked, [check the F-Cam controls](INSTALL.md#check-your-unit) and install the [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/v1.1.1/Enhanced-Head-Unit-Backup-Camera.apk) on the head unit. Keep the factory camera apps installed.
2. Open **Backup Camera**, tap **Open Accessibility**, and enable **Backup Camera**. This lets it read F-Cam’s controls and tap the input switch once after a shortcut launch.
3. Return to the app and tap **Open backup camera**. Verify the rear view. After setup, tap **Backup Camera** to launch it directly.

If reverse is active or the head unit cannot report its state, the shortcut stops. See [setup and troubleshooting](INSTALL.md) for details.

**Launcher developers** can still [integrate the AAR](INSTALL.md#add-the-library) or [build from source](BUILDING.md).

## Car head unit projects

Custom apps and tools for Microntek Android head units.

| Project | What it does | Availability |
| --- | --- | --- |
| [Enhanced Head Unit Phone](https://github.com/HamzaETTH/Enhanced-Head-Unit-Phone) | Make Bluetooth calls, search contacts and minimize calls to a floating timer. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Phone/releases/latest) |
| [Enhanced Head Unit Backup Camera](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera) | Automatically select the rear camera on launch, full screen or in split screen. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/v1.1.1/Enhanced-Head-Unit-Backup-Camera.apk) · [AAR](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest) |
| [Enhanced Head Unit Dashcam](https://github.com/HamzaETTH/Enhanced-Head-Unit-Dashcam) | Fix a Traffic Safety Guard USB crash and save recordings for external players. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Dashcam/releases/latest) |

---

[Report an issue](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/issues)
