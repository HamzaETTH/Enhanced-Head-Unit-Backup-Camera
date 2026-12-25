<p align="center">
  <img src="assets/camera.svg" alt="" width="80">
</p>
<h1 align="center">Enhanced Head Unit Backup Camera</h1>
<p align="center"><strong>Automatically switch F-Cam to the backup camera on launch.</strong><br>
See the rear view full screen or side by side with Waze.</p>
<p align="center">
  <a href="https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest"><img src="https://img.shields.io/github/v/release/HamzaETTH/Enhanced-Head-Unit-Backup-Camera?label=Android%20library&amp;color=197556&amp;style=for-the-badge" alt="Latest Android library"></a>
  <img src="https://img.shields.io/badge/Android-13-143e56?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android 13">
  <img src="https://img.shields.io/badge/Qualcomm-QCM6125-143e56?style=for-the-badge" alt="Qualcomm QCM6125">
</p>
<p align="center">
  <a href="#split-screen-with-waze">Split screen</a> &nbsp;·&nbsp;
  <a href="#how-it-works">How it works</a> &nbsp;·&nbsp;
  <a href="#compatibility">Compatibility</a> &nbsp;·&nbsp;
  <a href="#installation">Installation</a> &nbsp;·&nbsp;
  <a href="BUILDING.md">Build from source</a>
</p>

Tap **Backup cam** to see behind the car without shifting into reverse. If F-Cam opens on the front camera, the shortcut switches to the rear camera for you. No second tap needed.

## Split screen with Waze

I also got **Waze + F-Cam** working in split screen on my Eonon. One tap opens the map on one side and the backup camera on the other. The same automatic rear selection works in both modes.

On other head units, the launcher and factory F-Cam app need to support split screen. If Android opens F-Cam full screen, Waze stays in the background.

## How it works

| Action | Result |
| --- | --- |
| Tap **Backup cam** | Opens F-Cam and selects the rear input once if the front controls are visible. |
| Tap **Waze + F-Cam** | Opens Waze and the rear camera side by side on compatible setups. |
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

Both shortcuts use the stock F-Cam app. The factory reverse screen and adjustable parking lines stay unchanged. See [test results and compatibility notes](BUILDING.md#verification).

## Installation

This is a **developer release** for an Android launcher. The AAR is a library to include in your app. It cannot be opened as an APK on the head unit.

1. Download the library and checksums from [Releases](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest) or [build from source](BUILDING.md).
2. Follow [the integration guide](INSTALL.md) to connect your launcher button, vehicle state reader and accessibility service.
3. Check the manual camera switch while parked before enabling automatic selection.

Keep the original camera apps installed. No firmware changes or global resizing settings are required.

## Car head unit projects

Custom apps and tools for Microntek Android head units.

| Project | What it does | Availability |
| --- | --- | --- |
| [Enhanced Head Unit Phone](https://github.com/HamzaETTH/Enhanced-Head-Unit-Phone) | Make Bluetooth calls, search contacts and minimize calls to a floating timer. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Phone/releases/latest) |
| [Enhanced Head Unit Backup Camera](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera) | Automatically select the rear camera on launch, full screen or in split screen with Waze. | [Android library (AAR)](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/releases/latest) |
| [Enhanced Head Unit Dashcam](https://github.com/HamzaETTH/Enhanced-Head-Unit-Dashcam) | Fix a Traffic Safety Guard USB crash and save recordings for external players. | [APK](https://github.com/HamzaETTH/Enhanced-Head-Unit-Dashcam/releases/latest) |

---

[Report an issue](https://github.com/HamzaETTH/Enhanced-Head-Unit-Backup-Camera/issues)
