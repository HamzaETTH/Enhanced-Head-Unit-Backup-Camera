<p align="center">
  <img src="assets/camera.svg" alt="" width="80">
</p>
<h1 align="center">Enhanced Head Unit Backup Camera</h1>
<p align="center"><strong>Automatically switch F-Cam to the backup camera on launch.</strong><br>
Use the rear camera full screen or alongside an app you choose.</p>
<p align="center">
  <a href="https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest/download/Enhanced-Head-Unit-Backup-Camera.apk"><img src="https://img.shields.io/github/v/release/HamzaETTH/Enhanced-Head-Unit-Backup-Camera?label=Download%20APK&amp;color=197556&amp;style=for-the-badge" alt="Download signed APK"></a>
  <img src="https://img.shields.io/badge/Android-13-143e56?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android 13">
  <img src="https://img.shields.io/badge/Qualcomm-QCM6125-143e56?style=for-the-badge" alt="Qualcomm QCM6125">
</p>
<p align="center">
  <a href="#tested-in-the-car">In-car tests</a> &nbsp;·&nbsp;
  <a href="#f-cam-preview">F-Cam preview</a> &nbsp;·&nbsp;
  <a href="#split-screen">Split screen</a> &nbsp;·&nbsp;
  <a href="#how-it-works">How it works</a> &nbsp;·&nbsp;
  <a href="#compatibility">Compatibility</a> &nbsp;·&nbsp;
  <a href="#installation">Installation</a> &nbsp;·&nbsp;
  <a href="BUILDING.md">Build from source</a>
</p>

**[Download Backup Camera APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest/download/Enhanced-Head-Unit-Backup-Camera.apk)** · [Setup](INSTALL.md) · [Release notes and checksums](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest)

Install on a compatible Android head unit and keep your current launcher. Tap **Backup Camera** to see behind the car without shifting into reverse. If F-Cam opens on the front camera, the shortcut switches to the rear camera for you.

**[Download original F-Cam 1.0 APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/download/factory-fcam-1.0/HCTFrontView.apk)** · [Factory file details and checksum](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/tag/factory-fcam-1.0)

This is the unmodified `HCTFrontView.apk` from an Eonon QCM6125 running Android 13. If your unit already has F-Cam, keep it installed. You only need **Backup Camera** above for automatic rear selection.

## Tested in the car

I tested patched versions of F-Cam in my car on December 26, 2026. My **Eonon QCM6125 running Android 13** has only a rear camera connected. In Auto mode, previews 2 and 3 both opened directly on the live rear feed.

| Build | What worked on the head unit |
| --- | --- |
| F-Cam 1.1 preview 2 | Picture-in-picture kept the rear video playing in a floating window over the dashboard. |
| F-Cam 1.1 preview 3 | The full-screen buttons faded after three idle seconds. A tap brought them back without switching cameras or interrupting the video. |

The public **Backup Camera v1.1.1** companion passed simulated tests and still needs its own in-car check. [See the test results by build](BUILDING.md#verification).

## F-Cam preview

[F-Cam 1.1 preview 4](factory/README.md) puts the camera switch, startup setting and picture-in-picture button on one movable bar. Tap **Rear** or **Front** to switch cameras. Drag the bar to any corner or to the center of the top or bottom edge. It snaps into place and remembers your choice.

<p>
  <img src="factory/screenshots/rear-camera.png" width="252" alt="Rear camera control bar with drag handle, startup setting and picture-in-picture">
  <img src="factory/screenshots/front-camera.png" width="300" alt="Front camera control bar with the extra mirror button">
</p>

Tap **Startup camera** to choose which camera opens first. This selection takes effect the next time you open F-Cam.

<img src="factory/screenshots/startup-camera.png" width="420" alt="Startup camera settings with Auto selected, followed by Rear camera and Front camera">

These screenshots come from the Android 13 tests for preview 4. The [patch source](factory/) is available separately. The two APK downloads above do not include these preview controls.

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

## Installation

1. While parked, [check the F-Cam controls](INSTALL.md#check-your-unit) and install the [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest/download/Enhanced-Head-Unit-Backup-Camera.apk) on the head unit. Keep the factory camera apps installed.
2. Open **Backup Camera**, tap **Open Accessibility**, and enable **Backup Camera**. This lets it read F-Cam’s controls and tap the input switch once after a shortcut launch.
3. Return to the app and tap **Open backup camera**. Verify the rear view. After setup, tap **Backup Camera** to launch it directly.

If reverse is active or the head unit cannot report its state, the shortcut stops. See [setup and troubleshooting](INSTALL.md) for details.

**Launcher developers** can still [integrate the AAR](INSTALL.md#add-the-library) or [build from source](BUILDING.md).

## Car head unit projects

Custom apps and tools for Microntek Android head units.

| Project | What it does | Availability |
| --- | --- | --- |
| [Enhanced Head Unit Phone](https://github.com/HamzaETTH/Enhanced-Head-Unit-Phone) | Make Bluetooth calls, search contacts and minimize calls to a floating timer. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Phone/releases/latest) |
| [Enhanced Head Unit Backup Camera](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera) | Automatically select the rear camera on launch, full screen or in split screen. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest/download/Enhanced-Head-Unit-Backup-Camera.apk) · [AAR](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest) |
| [Enhanced Head Unit Dashcam](https://github.com/HamzaETTH/Enhanced-Head-Unit-Dashcam) | Fix a Traffic Safety Guard USB crash and save recordings for external players. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Dashcam/releases/latest) |

---

[Report an issue](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/issues)
